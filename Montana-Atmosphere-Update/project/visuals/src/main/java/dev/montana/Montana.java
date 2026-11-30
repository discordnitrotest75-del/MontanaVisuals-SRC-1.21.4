package dev.montana;

import dev.montana.core.Category;
import dev.montana.core.ConfigManager;
import dev.montana.core.KeySetting;
import dev.montana.core.Module;
import dev.montana.core.ModuleManager;
import dev.montana.gui.ClickGui;
import dev.montana.hud.HudModule;
import dev.montana.hud.Notifications;
import dev.montana.modules.Modules;
import dev.montana.modules.ThemeModule;
import dev.montana.render.Anim;
import dev.montana.render.Blur;
import dev.montana.render.R2D;
import dev.montana.render.W3D;
import dev.montana.util.Compat;
import dev.montana.util.Sounds;
import dev.montana.util.Tracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.util.ActionResult;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;

public class Montana implements ClientModInitializer {
    public static final String VERSION = "0.10.4-renderfix-rc1";
    public static final Logger LOG = LoggerFactory.getLogger("Montana");
    public static KeyBinding guiKey;
    private static final long START = System.nanoTime();
    private static boolean initialized;
    private static final Matrix4f VIEW = new Matrix4f(), PROJ = new Matrix4f();
    private static boolean pendingCompat;
    private static float pendingDelta;

    public static Path dir() { return FabricLoader.getInstance().getGameDir().resolve("montana"); }

    public static float time() { return (System.nanoTime() - START) / 1e9f; }

    private static boolean lockShown;
    private static boolean licenseWasActive;
    private static boolean licenseNoticeShown;
    @Override
    public void onInitializeClient() {
        License.load(FabricLoader.getInstance().getGameDir());
        licenseWasActive = License.allowed();
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer player) { helper.register(new dev.montana.cosmetics.WingFeature(player)); helper.register(new dev.montana.cosmetics.AccessoryFeature(player)); }
        });
        Modules.registerAll();
        ConfigManager.loadStartup();
        // Keep the user's existing settings; reference presets are explicitly selected in the menu.
        initialized = true;

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.montana.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Montana Visuals"));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) onAttack(entity);
            return ActionResult.PASS;
        });

        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player && hand == net.minecraft.util.Hand.MAIN_HAND) dev.montana.modules.KnifeSkinsModule.onBlockHit();
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!License.allowed()) {
                if (licenseWasActive) {
                    licenseWasActive = false;
                    dev.montana.fx.VisualWeather.clear();dev.montana.fx.SnowSurface.clear();
                    for (Module m : ModuleManager.all()) if (m.configuredEnabled()) m.setEnabledSilent(false);
                    if (mc.currentScreen instanceof ClickGui) mc.setScreen(null);
                }
                if (!licenseNoticeShown && mc.player != null) {
                    licenseNoticeShown = true;
                    mc.player.sendMessage(net.minecraft.text.Text.literal("Montana: лицензия недействительна или её срок истёк. Обратитесь к владельцу за новым ключом."), false);
                }
                return;
            }
            if (mc.currentScreen instanceof net.minecraft.client.gui.screen.TitleScreen && !(mc.currentScreen instanceof dev.montana.gui.MontanaTitleScreen)) { if(!lockShown){lockShown=true;mc.setScreen(new dev.montana.gui.MontanaLockScreen());}else mc.setScreen(new dev.montana.gui.MontanaTitleScreen()); }
            Tracker.tick(mc);
            ModuleManager.tick();
            dev.montana.fx.VisualWeather.tick();
            dev.montana.modules.Snowfall.fadeTick();
            dev.montana.fx.SnowSurface.tick();
            while (guiKey.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new ClickGui());
            }
        });

        WorldRenderEvents.LAST.register(ctx -> {
            float td = ctx.tickCounter().getTickDelta(false);
            VIEW.set(ctx.positionMatrix());
            PROJ.set(ctx.projectionMatrix());
            pendingDelta = td;
            pendingCompat = true;
            // With a shader pack the effects are drawn after Iris' final pass (see GameRendererMixin).
            if (!Compat.shaderPackActive()) renderCompat(ctx.camera());
            // With Iris, draw after its world composite and before the hand.
        });

        HudRenderCallback.EVENT.register((ctx, tc) -> renderHud(ctx, tc.getTickDelta(false)));

        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { if (License.allowed()) ConfigManager.saveState();
            if(dev.montana.modules.WetFloor.I!=null)dev.montana.modules.WetFloor.I.release();
            if(dev.montana.modules.RealisticRain.I!=null)dev.montana.modules.RealisticRain.I.releaseSurfaces();
        });
        // автосохранение
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(60_000);
                } catch (InterruptedException e) {
                    return;
                }
                MinecraftClient.getInstance().execute(() -> { if (License.allowed()) ConfigManager.saveState(); });
            }
        }, "Montana-autosave");
        t.setDaemon(true);
        t.start();
        LOG.info("Montana Visuals " + VERSION + " loaded, modules: " + ModuleManager.all().size());
    }

    /** Вызывается из GameRendererMixin после отрисовки мира (режим совместимости с шейдерами). */
    public static void renderCompat(Camera camera) {
        if (!License.allowed()) return;
        if (!pendingCompat) return;
        pendingCompat = false;
        com.mojang.blaze3d.systems.RenderSystem.backupProjectionMatrix();
        com.mojang.blaze3d.systems.RenderSystem.setProjectionMatrix(PROJ, com.mojang.blaze3d.systems.ProjectionType.PERSPECTIVE);
        var mv = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.set(VIEW);
        try {
            var cp = camera.getPos();
            dev.montana.fx.Proj.update(VIEW, PROJ, cp.x, cp.y, cp.z);
            render3D(camera, pendingDelta, false);
        } finally {
            mv.popMatrix();
            com.mojang.blaze3d.systems.RenderSystem.restoreProjectionMatrix();
        }
    }

    public static void frameStart() {
        Blur.frame++;
        Anim.speedMul = ThemeModule.I != null ? ThemeModule.I.speed.f() : 1f;
        Anim.frame();
        dev.montana.modules.Zoom.frame();
        dev.montana.modules.FreeLook.frame();
    }

    private static final dev.montana.util.FailureThrottle FAILURES=new dev.montana.util.FailureThrottle(256,5_000_000_000L);
    private static void renderFailure(String stage,Throwable error){if(error instanceof VirtualMachineError fatal)throw fatal;if(error instanceof ThreadDeath fatal)throw fatal;if(FAILURES.allow(stage,System.nanoTime()))LOG.error(stage,error);}

    private static void render3D(Camera camera, float td, boolean skipMedia) {
        if (!License.allowed()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        W3D.begin(camera, Anim.dt(), time());
        try{dev.montana.fx.SnowSurface.render(td);dev.montana.modules.Snowfall.fadeRender(td);}catch(Throwable error){W3D.restoreState();renderFailure("continuous snow",error);}
        List<Module> all = ModuleManager.all();
        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            if (!m.isEnabled() || (skipMedia && m instanceof dev.montana.hud.MediaHud)) continue;
            try {
                m.onRender3D(td);
            } catch (Throwable e) {
                W3D.restoreState();renderFailure("render3D " + m.name,e);
            } finally { W3D.blend=W3D.ADD;W3D.solid=false; }

        }
        try{W3D.flush();}catch(Throwable error){renderFailure("world batch flush",error);}
        dev.montana.modules.Marks marks = ModuleManager.get(dev.montana.modules.Marks.class);
        if (marks != null && marks.isEnabled()) {
            try { marks.renderWorldLabels(td); } catch (Throwable e) { renderFailure("world marks",e); }
        }
        var trail=ModuleManager.get(dev.montana.modules.VisualEffects.Trails.class);
        if(trail!=null&&trail.isEnabled()){try{trail.renderLabels();}catch(Throwable e){renderFailure("trail text",e);}}
        dev.montana.hud.MediaHud media = ModuleManager.get(dev.montana.hud.MediaHud.class);
        if (!skipMedia && media != null && media.isEnabled()) {
            try { media.renderWorldText(td); } catch (Throwable e) { renderFailure("world lyrics",e); }
        }
    }

    private static void renderHud(DrawContext ctx, float td) {
        if (!License.allowed()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        try{dev.montana.modules.ScreenBokeh.draw(ctx,td);}catch(Throwable error){renderFailure("screen bokeh",error);}
        if (mc.options.hudHidden) return;
        R2D.uiScale = ThemeModule.I != null ? ThemeModule.I.hudScale() : 1f;
        R2D.begin(ctx);
        try {
            List<Module> all = ModuleManager.all();
            boolean editor = mc.currentScreen instanceof ClickGui g && g.hudEditor();
            // A single downsampled backdrop is shared by all glass HUD panels.
            if (!editor && ThemeModule.I != null && ThemeModule.I.needsHudBlur() && ThemeModule.I.hudGlass.on()) {
                boolean hasHud = false;
                for (Module m : all) if (m instanceof HudModule && m.isEnabled()) { hasHud = true; break; }
                if (hasHud) Blur.capture();
            }
            for (int i = 0; i < all.size(); i++) {
                Module m = all.get(i);
                if (!m.isEnabled() || (m instanceof dev.montana.hud.HudStats stat && !dev.montana.hud.HudIndicators.visible(stat))) continue;
                try {
                    if (m instanceof HudModule h) { if (!editor) h.renderAt(false); }
                    else m.onRender2D(td);
                } catch (Throwable e) {
                    renderFailure("hud " + m.name,e);
                }
            }
            Notifications.render();
        } finally {
            R2D.end();
        }
    }

    // ------------------------------------------------------------ события

    public static void onAttack(Entity e) {
        if (!License.allowed()) return;
        Tracker.onAttack(e);
        for (Module m : ModuleManager.all()) if (m.isEnabled()) {
            try { m.onAttack(e); } catch (Throwable t) { LOG.error("attack " + m.name, t); }
        }
    }

    public static void onModuleToggled(Module m) {
        if (!initialized) return;
        if (m.category != null) {
            Notifications.moduleToggled(m);
            Sounds.play(m.isEnabled() ? Sounds.TOGGLE_ON : Sounds.TOGGLE_OFF, 1f);
        }
    }

    /** Клавиши в игре: бинды модулей. */
    public static boolean onKey(int key, int action) {
        if (!License.allowed()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (key == GLFW.GLFW_KEY_UNKNOWN) return false;
        if (mc.currentScreen != null) {
            if (action == GLFW.GLFW_RELEASE) for (Module m : ModuleManager.all()) if (m.bind.hold && m.bind.get() == key) m.setEnabled(false);
            return false;
        }
        boolean eat = false;
        for (Module m : ModuleManager.all()) {
            KeySetting b = m.bind;
            if (b.get() == key) {
                if (b.hold) {
                    if (action == GLFW.GLFW_PRESS) m.setEnabled(true);
                    else if (action == GLFW.GLFW_RELEASE) m.setEnabled(false);
                } else if (action == GLFW.GLFW_PRESS) m.toggle();
            }
            if (m.isEnabled()) {
                try { eat |= m.onKey(key, action); } catch (Throwable t) { LOG.error("key " + m.name, t); }
            }
        }
        return eat;
    }

    public static boolean onMouse(int button, int action) {
        if (!License.allowed()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        int code = -100 - button;
        if (mc.currentScreen != null) {
            dev.montana.hud.MediaHud media = ModuleManager.get(dev.montana.hud.MediaHud.class);
            if (media != null && media.isEnabled() && media.seekClick(button, action)) return true;
            if (action == GLFW.GLFW_RELEASE) for (Module m : ModuleManager.all()) if (m.bind.hold && m.bind.get() == code) m.setEnabled(false);
            return false;
        }
        boolean eat = false;
        for (Module m : ModuleManager.all()) {
            KeySetting b = m.bind;
            if (b.get() == code) {
                if (b.hold) {
                    if (action == GLFW.GLFW_PRESS) m.setEnabled(true);
                    else if (action == GLFW.GLFW_RELEASE) m.setEnabled(false);
                } else if (action == GLFW.GLFW_PRESS) m.toggle();
            }
            if (m.isEnabled()) {
                try { eat |= m.onMouse(button, action); } catch (Throwable t) { LOG.error("mouse " + m.name, t); }
            }
        }
        return eat;
    }

    public static boolean onScroll(double amount) {
        if (!License.allowed()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.currentScreen != null) return false;
        boolean eat = false;
        for (Module m : ModuleManager.all()) if (m.isEnabled()) {
            try { eat |= m.onScroll(amount); } catch (Throwable t) { LOG.error("scroll " + m.name, t); }
        }
        return eat;
    }

    public static boolean isCategoryModule(Module m) { return m.category == Category.VISUALS || m.category == Category.HUD || m.category == Category.UTILITIES; }
}
