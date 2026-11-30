package dev.montana.modules;


import dev.montana.knife.KnifeModels;
import dev.montana.knife.KnifeMotion;
import dev.montana.knife.Mesh;
import dev.montana.knife.Skin;
import dev.montana.core.BoolSetting;
import dev.montana.core.Category;
import dev.montana.core.KeySetting;
import dev.montana.core.ModeSetting;
import dev.montana.core.Module;
import dev.montana.core.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

/** Собственные 3D-модели ножей (керамбит, бабочка, штык M9) вместо предмета в руке от первого лица. */
public final class KnifeSkinsModule extends Module {
    public static KnifeSkinsModule I;
    private static final Identifier WHITE = Identifier.of("montana", "textures/misc/white.png");

    private final ModeSetting model = mode("Модель", "Керамбит", "Керамбит", "Бабочка", "Штык M9", "Охотничий", "Стилет", "Леденец", "Ледяной меч", "Молот подарков", "Посох снежинки");
    private final ModeSetting skinK = mode("Скин (керамбит)", Skin.KARAMBIT[0].name(), names(Skin.KARAMBIT));
    private final ModeSetting skinB = mode("Скин (бабочка)", Skin.BUTTERFLY[0].name(), names(Skin.BUTTERFLY));
    private final ModeSetting skinM = mode("Скин (M9)", Skin.M9[0].name(), names(Skin.M9));
    private final ModeSetting skinH = mode("Скин (охотничий)", Skin.HUNTSMAN[0].name(), names(Skin.HUNTSMAN));
    private final ModeSetting skinS = mode("Скин (стилет)", Skin.STILETTO[0].name(), names(Skin.STILETTO));
    private final ModeSetting skinC = mode("Скин (леденец)", Skin.CANDY[0].name(), names(Skin.CANDY));
    private final ModeSetting skinF = mode("Праздничный скин", Skin.FESTIVE[0].name(), names(Skin.FESTIVE));
    private final ModeSetting replace = mode("Заменять", "Мечи", "Мечи", "Любой предмет");
    private final BoolSetting swing = bool("Анимация удара", true),drawAnimation=bool("Анимация доставания",true),knifeSounds=bool("Звуки ножей",true);
    private final NumberSetting knifeVolume=num("Громкость звуков ножа",0,1,.05,.65);
    private final NumberSetting animationSpeed=num("Скорость анимации ножа",.4,2,.1,1);
    private final BoolSetting showHands = bool("Показывать руки с ножом", true);
    private final BoolSetting idleAnimation = bool("Покачивание ножа", true);
    private final NumberSetting idleStrength = num("Сила покачивания", 0, 2, .1, 1);
    private final BoolSetting glow = bool("Яркий свет", false);
    private final KeySetting inspectKey = key("Осмотр", GLFW.GLFW_KEY_Y);
    private final NumberSetting x = num("X смещение", -1, 1, 0.01, 0);
    private final NumberSetting y = num("Y смещение", -1, 1, 0.01, 0);
    private final NumberSetting z = num("Z смещение", -1, 1, 0.01, 0);
    private final NumberSetting scale = num("Масштаб", 0.4, 2.0, 0.01, 1.0);
    private final NumberSetting rx = num("Поворот X", -180, 180, 1, -18);
    private final NumberSetting ry = num("Поворот Y", -180, 180, 1, -55);
    private final NumberSetting rz = num("Поворот Z", -180, 180, 1, -8);

    private final java.util.Map<String,Mesh> cache = new java.util.HashMap<>();
    private final java.util.Map<Integer,KnifeModels.ButterflyParts> butterflyCache = new java.util.HashMap<>();
    private long inspectStart,drawStart;
    private String lastHeld="";
    private int cachedSlot=-99,cachedModel=-99,cachedSkin=-99;private Object cachedItem;
    private boolean wasDown;private long pendingImpactAt;private String pendingImpact;private float lastSwing;private boolean alternateSwing;
    private KnifeMotion.Pose lastPose, transitionFrom;
    private float currentIdle;
    private int animationState = -1; private long transitionStart;
    @Override public void onEnable(){lastHeld="";inspectStart=0;drawStart=0;lastPose=null;transitionFrom=null;animationState=-1;pendingImpact=null;pendingImpactAt=0;}
    @Override public void onDisable(){lastHeld="";inspectStart=0;drawStart=0;lastPose=null;transitionFrom=null;animationState=-1;pendingImpact=null;pendingImpactAt=0;}
    private KnifeModels.ButterflyParts butterflyParts(int skin){int i=Math.max(0,Math.min(Skin.BUTTERFLY.length-1,skin));return butterflyCache.computeIfAbsent(i,n->KnifeModels.butterflyParts(Skin.BUTTERFLY[n]));}
    private static float unitProgress(long start,float seconds){return KnifeMotion.progress(System.nanoTime(),start,seconds);}


    public KnifeSkinsModule() {
        super("Knife Skins", "Собственные модели ножей и скины", Category.COSMETICS, "swords");
        I = this;
        knifeVolume.visibleIf(knifeSounds::on);
        idleStrength.visibleIf(idleAnimation::on);
        skinK.visibleIf(() -> model.index() == 0);
        skinB.visibleIf(() -> model.index() == 1);
        skinM.visibleIf(() -> model.index() == 2);
        skinH.visibleIf(() -> model.index() == 3); skinS.visibleIf(() -> model.index() == 4); skinC.visibleIf(() -> model.index() == 5); skinF.visibleIf(() -> model.index() >= 6);
    }

    /** Выбрать нож из меню косметики. */
    public static void equip(int m, int s) {
        KnifeSkinsModule k = I;
        if (k == null) return;
        k.model.setIndex(m);
        k.skinSetting(m).setIndex(s);
        k.setEnabled(true);
    }

    public static boolean isModelEquipped(int m) { return I != null && I.isEnabled() && I.model.index()==m; }
    public static void equipModel(int m) { if(I!=null) equip(m,I.skinIndex(m)); }
    public static boolean handsEnabled(){return I!=null&&I.showHands.on();}
    public static void toggleHands(){if(I!=null)I.showHands.toggle();}
    /** Apply the same visual pose to the native skinned arm. No copied skin mesh or texture. */
    public static void applyHandPose(MatrixStack m,Hand hand,float equip){
        var k=I;if(k==null||k.lastPose==null)return;
        var p=k.lastPose;CustomHand.apply(m,hand,false);
        // Rotate around the knife's view-space grip; native player renderer retains slim/wide arms and sleeve layers.
        m.translate(.55f+k.x.f(),-.32f+k.y.f()-.6f*equip,-.8f+k.z.f());
        m.translate(p.x(),p.y()+k.currentIdle*.4f,p.z());
        boolean fingerSpin=k.cachedModel==0&&(k.animationState==0||k.animationState==1);
        float wristRoll=fingerSpin?(float)Math.sin(p.rz())*.12f:p.rz();
        m.multiply(new Quaternionf().rotateXYZ(p.rx(),p.ry(),wristRoll+k.currentIdle));
        m.translate(-.55f,.32f,.8f);
    }

    public static void unequip() {
        if (I != null) I.setEnabled(false);
    }

    public static boolean isEquipped(int m, int s) {
        KnifeSkinsModule k = I;
        return k != null && k.isEnabled() && k.model.index() == m && k.skinIndex(m) == s;
    }

    public static Mesh previewMesh(int m, int s) {
        return I == null ? null : I.mesh(m, s);
    }

    private static String[] names(Skin[] s) {
        String[] r = new String[s.length];
        for (int i = 0; i < s.length; i++) r[i] = s[i].name();
        return r;
    }

    private ModeSetting skinSetting(int m) { return switch(m) { case 1 -> skinB; case 2 -> skinM; case 3 -> skinH; case 4 -> skinS; case 5 -> skinC; case 6,7,8 -> skinF; default -> skinK; }; }
    private int skinIndex(int m) { return skinSetting(m).index(); }
    private Mesh mesh(int m, int s) {
        Skin[] list = switch(m) {case 1 -> Skin.BUTTERFLY; case 2 -> Skin.M9; case 3 -> Skin.HUNTSMAN; case 4 -> Skin.STILETTO; case 5 -> Skin.CANDY; case 6,7,8 -> Skin.FESTIVE; default -> Skin.KARAMBIT;};
        int idx=Math.max(0,Math.min(list.length-1,s));
        return cache.computeIfAbsent(m+":"+idx, ignored -> KnifeModels.build(m,list[idx]));
    }

    @Override
    public void onTick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean d = mc.currentScreen == null && inspectKey.get() >= 0 && GLFW.glfwGetKey(mc.getWindow().getHandle(), inspectKey.get()) == GLFW.GLFW_PRESS;
        if (d && !wasDown && holdsKnife(mc)) {inspectStart = System.nanoTime();drawStart=0;playKnife(model.index()==1?"montana_knife_butterfly_inspect":"montana_knife_inspect",1f);}
        wasDown = d;
    }

    private boolean holdsKnife(MinecraftClient mc){if(mc.player==null)return false;ItemStack item=mc.player.getMainHandStack();return !item.isEmpty()&&(!replace.is("Мечи")||item.isIn(ItemTags.SWORDS));}
    private void playKnife(String name,float pitch){
        if(!knifeSounds.on()||knifeVolume.f()<=0)return;
        try {String own=switch(name){case "csgo_draw"->model.index()==1?"montana_knife_butterfly_draw":"montana_knife_draw";case "csgo_swing"->"montana_knife_slash";case "csgo_hit","csgo_wall"->"montana_knife_impact";default->name;};var event=net.minecraft.sound.SoundEvent.of(Identifier.of("montana",own));MinecraftClient.getInstance().getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(event,pitch,knifeVolume.f()));}
        catch(Exception e){dev.montana.Montana.LOG.warn("Knife sound failed",e);}
    }
    // Record contact only; sound is emitted once when the corresponding swing starts.
    public static void onBlockHit(){var k=I;var mc=MinecraftClient.getInstance();if(k==null||!k.isEnabled()||!k.holdsKnife(mc)||mc.player==null||mc.player.isSpectator())return;k.pendingImpact="csgo_wall";k.pendingImpactAt=System.nanoTime();}
    @Override public void onAttack(net.minecraft.entity.Entity target){var mc=MinecraftClient.getInstance();if(holdsKnife(mc)){pendingImpact="csgo_hit";pendingImpactAt=System.nanoTime();}}

    /** Вызывается миксином HeldItemRenderer; true = ванильный предмет рисовать не нужно. */
    public static boolean render(Hand hand, ItemStack item, float swingProgress, float equip, MatrixStack m, VertexConsumerProvider vcp, int light) {
        KnifeSkinsModule k = I;
        if (k == null || !k.isEnabled() || hand != Hand.MAIN_HAND) return false;
        if(item.isEmpty()||(k.replace.is("Мечи")&&!item.isIn(ItemTags.SWORDS))){k.lastHeld="";k.lastPose=null;k.transitionFrom=null;k.animationState=-1;k.lastSwing=0;k.inspectStart=0;k.drawStart=0;k.pendingImpact=null;return false;}
        var player=MinecraftClient.getInstance().player;int slot=player==null?-1:player.getInventory().selectedSlot;
        int heldModel=k.model.index(),heldSkin=k.skinIndex(heldModel);
        if(k.lastHeld.isEmpty()||slot!=k.cachedSlot||item.getItem()!=k.cachedItem||heldModel!=k.cachedModel||heldSkin!=k.cachedSkin){k.lastHeld="held";k.cachedSlot=slot;k.cachedItem=item.getItem();k.cachedModel=heldModel;k.cachedSkin=heldSkin;k.lastPose=null;k.animationState=-1;k.drawStart=System.nanoTime();k.inspectStart=0;k.lastSwing=0;k.playKnife("csgo_draw",1f);}
        int type=k.model.index();Mesh mesh=type==1?null:k.mesh(type,k.skinIndex(type));
        if(swingProgress>.001f&&k.lastSwing<=.001f){k.alternateSwing=!k.alternateSwing;k.inspectStart=0;k.drawStart=0;String sound=k.pendingImpact!=null&&System.nanoTime()-k.pendingImpactAt<300_000_000L?k.pendingImpact:"csgo_swing";k.pendingImpact=null;k.pendingImpactAt=0;k.playKnife(sound,1f);}k.lastSwing=swingProgress;
        float drawProgress=k.drawAnimation.on()?unitProgress(k.drawStart,1.05f/KnifeMotion.speed(k.animationSpeed.f())):1;
        float inspectProgress=unitProgress(k.inspectStart,2.1f/KnifeMotion.speed(k.animationSpeed.f()));
        KnifeMotion.Pose pose=(k.swing.on()&&swingProgress>.001f)?KnifeMotion.attack(type,swingProgress,k.alternateSwing):inspectProgress<1?KnifeMotion.inspect(type,inspectProgress):KnifeMotion.draw(type,drawProgress);
        int state=(k.swing.on()&&swingProgress>.001f)?2:inspectProgress<1?1:drawProgress<1?0:3;
        if(k.animationState!=state){k.transitionFrom=k.lastPose;k.transitionStart=System.nanoTime();k.animationState=state;}
        if(k.transitionFrom!=null){float t=unitProgress(k.transitionStart,.12f/KnifeMotion.speed(k.animationSpeed.f()));pose=KnifeMotion.blend(k.transitionFrom,pose,t);if(t>=1)k.transitionFrom=null;}
        k.lastPose=pose;
        m.push();
        try {
        CustomHand.apply(m,hand,false);
        m.translate(0.55f+k.x.f(),-0.32f+k.y.f()-0.6f*equip,-0.8f+k.z.f());
        m.multiply(new Quaternionf().rotateXYZ((float)Math.toRadians(k.rx.get()),(float)Math.toRadians(k.ry.get()),(float)Math.toRadians(k.rz.get())));
        float idle=k.idleAnimation.on()?(float)Math.sin(System.nanoTime()/1.0e9*1.4)*.010f*k.idleStrength.f():0;
        k.currentIdle=idle;
        m.translate(pose.x(),pose.y()+idle*.4f,pose.z());
        if(type==0&&(inspectProgress<1||drawProgress<1)&&swingProgress<=.001f){m.translate(0,-.265f,0);m.multiply(new Quaternionf().rotateXYZ(pose.rx(),pose.ry(),pose.rz()+idle));m.translate(0,.265f,0);}
        else m.multiply(new Quaternionf().rotateXYZ(pose.rx(),pose.ry(),pose.rz()+idle));
        float sc = k.scale.f();
        m.scale(sc, sc, sc);

        int renderLight=k.glow.get()?15728880:light;
        if(type==1){
            var parts=k.butterflyParts(k.skinIndex(type));drawMesh(parts.blade(),m,vcp,renderLight);
            float left=pose.left(),right=pose.right();
            drawHandle(parts.left(),-1,left,m,vcp,renderLight);drawHandle(parts.right(),1,right,m,vcp,renderLight);
        }else drawMesh(mesh,m,vcp,renderLight);
        } finally { m.pop(); }
        return true;
    }
    private static void drawHandle(Mesh mesh,int side,float angle,MatrixStack m,VertexConsumerProvider vcp,int light){
        m.push();try{m.translate(-.012f,0,side*.03f);m.multiply(new Quaternionf().rotateZ(side*angle));m.translate(.012f,0,-side*.03f);drawMesh(mesh,m,vcp,light);}finally{m.pop();}
    }
    private static void drawMesh(Mesh mesh,MatrixStack m,VertexConsumerProvider vcp,int light) {
        VertexConsumer vc=vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE)); MatrixStack.Entry en=m.peek();
        for(int q=0;q<mesh.n;q++) {float nx=mesh.nor[q*3],ny=mesh.nor[q*3+1],nz=mesh.nor[q*3+2];
            for(int v=0;v<4;v++){int c=mesh.col[q*4+v];vc.vertex(en,mesh.pos[q*12+v*3],mesh.pos[q*12+v*3+1],mesh.pos[q*12+v*3+2]).color(c>>16&255,c>>8&255,c&255,255).texture(.5f,.5f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(en,nx,ny,nz);}
        }
    }
}
