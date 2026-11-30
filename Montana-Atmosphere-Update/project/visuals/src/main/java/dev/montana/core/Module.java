package dev.montana.core;

import dev.montana.Montana;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public final String name;
    public final String description;
    public final Category category;
    public final String icon;
    public final List<Setting<?>> settings = new ArrayList<>();
    public final KeySetting bind = new KeySetting("Bind", KeySetting.NONE);

    private boolean enabled;
    /** Текущая группа для новых настроек. */
    private String currentGroup;

    // GUI state
    public float toggleAnim, hoverAnim;

    protected Module(String name, String description, Category category, String icon) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.icon = icon;
    }

    protected <S extends Setting<?>> S add(S s) {
        s.group = currentGroup;
        settings.add(s);
        return s;
    }

    protected void group(String g) { currentGroup = g; }

    protected BoolSetting bool(String n, boolean def) { return add(new BoolSetting(n, def)); }
    protected NumberSetting num(String n, double min, double max, double step, double def) { return add(new NumberSetting(n, min, max, step, def)); }
    protected ModeSetting mode(String n, String def, String... modes) { return add(new ModeSetting(n, def, modes)); }
    protected MultiSetting multi(String n, String[] options, String... defs) { return add(new MultiSetting(n, options, defs)); }
    protected ColorSetting color(String n) { return add(new ColorSetting(n)); }
    protected ColorSetting color(String n, ColorSetting.Mode m, int argb) { return add(new ColorSetting(n, m, argb)); }
    protected TextSetting text(String n, String def) { return add(new TextSetting(n, def)); }
    protected KeySetting key(String n, int def) { return add(new KeySetting(n, def)); }
    protected ButtonSetting button(String n, Runnable r) { return add(new ButtonSetting(n, r)); }

    public boolean isEnabled() { return enabled && dev.montana.License.allowed(); }
    public boolean configuredEnabled() { return enabled; }

    public void setEnabled(boolean v) {
        if (v && !dev.montana.License.allowed()) return;
        if (enabled == v) return;
        enabled = v;
        try {
            if (v) { if (dev.montana.License.allowed()) onEnable(); } else onDisable();
        } catch (Throwable t) {
            Montana.LOG.error("Module " + name + " toggle failed", t);
        }
        Montana.onModuleToggled(this);
    }

    /** Установить без уведомлений (при загрузке конфига). */
    public void setEnabledSilent(boolean v) {
        if (enabled == v) return;
        enabled = v;
        try {
            if (v) { if (dev.montana.License.allowed()) onEnable(); } else onDisable();
        } catch (Throwable t) {
            Montana.LOG.error("Module " + name + " toggle failed", t);
        }
        toggleAnim = v ? 1f : 0f;
    }

    public void toggle() { setEnabled(!enabled); }

    public boolean hasSettings() { return !settings.isEmpty(); }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}

    // ---- события (вызываются только у включённых модулей)
    /** Рисование в мире (W3D уже настроен на камеру). */
    public void onRender3D(float tickDelta) {}
    /** Рисование поверх экрана в юнитах R2D (не для перемещаемых виджетов). */
    public void onRender2D(float tickDelta) {}
    public void onAttack(net.minecraft.entity.Entity target) {}
    public void onJump() {}
    /** Смерть сущности; ours = мы били её последние секунды. */
    public void onDeath(net.minecraft.entity.LivingEntity e, boolean ours) {}
    public void onTotemPop(net.minecraft.entity.Entity e) {}
    /** Нажатие клавиши/кнопки в игре (без открытого экрана). true = поглотить. */
    public boolean onKey(int key, int action) { return false; }
    public boolean onMouse(int button, int action) { return false; }
    public boolean onScroll(double amount) { return false; }
}
