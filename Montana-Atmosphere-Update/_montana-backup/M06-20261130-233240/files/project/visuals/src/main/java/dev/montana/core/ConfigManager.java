package dev.montana.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.montana.Montana;
import dev.montana.hud.HudModule;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;

/** Конфиги в .minecraft/montana/configs/*.json, активный конфиг автосохраняется. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static String current = "default";
    private static boolean autosaveAllowed = true;

    private ConfigManager() {}

    public static Path dir() { return Montana.dir().resolve("configs"); }

    public static Path file(String name) { return dir().resolve(sanitize(name) + ".json"); }

    public static String sanitize(String n){return dev.montana.util.ConfigCodec.filename(n);}

    public static JsonObject serialize() {
        JsonObject root = new JsonObject();
        root.addProperty("version", Montana.VERSION);
        if(dev.montana.modules.ThemeModule.I!=null){
            root.addProperty("menuWallpaperRevision",5);
            root.addProperty("menuWallpaper",dev.montana.modules.ThemeModule.I.wallpaper.get());
            root.addProperty("menuWallpaperMotion",dev.montana.modules.ThemeModule.I.wallpaperMotion.on());
        }
        JsonObject mods = new JsonObject();
        for (Module m : ModuleManager.all()) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled() && !transientModule(m));
            o.add("bind", m.bind.save());
            JsonObject s = new JsonObject();
            for (Setting<?> st : m.settings) {
                JsonElement e = st.save();
                if (e != null && !e.isJsonNull()) s.add(key(st), e);
            }
            o.add("settings", s);
            if (m instanceof HudModule h) {
                o.addProperty("x", h.fx);
                o.addProperty("y", h.fy);
                o.addProperty("scale", h.scale);
            }
            mods.add(m.name, o);
        }
        root.add("modules", mods);
        return root;
    }

    /** Revision 4 renamed "Свои PNG"; revisions 4 and 5 move the previous defaults (winter picture, dark haze) to the snowfall video once. */
    private static void loadWallpaper(dev.montana.modules.ThemeModule theme, JsonElement e, int revision) {
        if (e == null || !e.isJsonPrimitive()) return;
        String v = e.getAsString();
        if (v.equals("Свои PNG")) v = "Свой файл";
        else if (revision < 4 && v.equals("Зимняя деревня") || revision < 5 && v.equals("Тёмная дымка")) v = "Снегопад";
        theme.wallpaper.set(v);
    }

    private static boolean transientModule(Module m) { return m.name.equals("Zoom") || m.name.equals("Free Look"); }

    private static String key(Setting<?> s) { return (s.group != null ? s.group + "/" : "") + s.name; }

    public static void apply(JsonObject root) {
        if (root == null || !root.has("modules")) return;
        JsonObject mods = root.getAsJsonObject("modules");
        var theme=dev.montana.modules.ThemeModule.I;
        if(theme!=null){
            int revision=root.has("menuWallpaperRevision")?root.get("menuWallpaperRevision").getAsInt():0;
            if(root.has("menuWallpaper"))loadWallpaper(theme,root.get("menuWallpaper"),revision);
            else if(mods.has("Theme")){var legacy=mods.getAsJsonObject("Theme");if(legacy.has("settings")){var settings=legacy.getAsJsonObject("settings");if(settings.has("Фон меню"))loadWallpaper(theme,settings.get("Фон меню"),0);}}
            if(root.has("menuWallpaperMotion"))theme.wallpaperMotion.load(root.get("menuWallpaperMotion"));
            // Preserve the user-selected wallpaper and motion preference; no forced theme migration.
        }
        for (Module m : ModuleManager.all()) {
            if (!mods.has(m.name)) continue;
            try {
                JsonObject o = mods.getAsJsonObject(m.name);
                if (o.has("bind")) m.bind.load(o.get("bind"));
                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting<?> st : m.settings) {
                        JsonElement e = s.get(key(st));
                        if (e == null) e = s.get(st.name);
                        if(e==null&&m.name.equals("Prediction")&&st.name.equals("Снаряды")){
                            var values=new com.google.gson.JsonArray();
                            boolean bows=!s.has("Лук, арбалет, трезубец")||s.get("Лук, арбалет, трезубец").getAsBoolean();
                            if(bows)for(String name:new String[]{"Лук","Арбалет","Трезубец"})values.add(name);
                            boolean throwsOn=!s.has("Жемчуг, снежки, яйца, зелья")||s.get("Жемчуг, снежки, яйца, зелья").getAsBoolean();
                            if(throwsOn){if(s.has("Что показывать"))for(var item:s.getAsJsonArray("Что показывать"))values.add(item);else for(String name:new String[]{"Жемчуг","Снежки","Яйца","Зелья","Опыт","Заряд ветра"})values.add(name);}
                            e=values;
                        }
                        if(e==null&&m.name.equals("Item Zones")&&st instanceof ColorSetting)e=s.get("Цвет границ");
                        if(e!=null&&m.name.equals("Hit Effects")&&st.name.equals("Стиль")&&(e.getAsString().equals("Молнии")||e.getAsString().equals("Ромбы")))e=new com.google.gson.JsonPrimitive("Евро");
                        if (e == null && m.name.equals("Cosmetics") && st.name.equals("Вариант косметики")) e=s.get("Вариант плаща");
                        if(e!=null){
                            if(m==dev.montana.modules.ThemeModule.I&&st==dev.montana.modules.ThemeModule.I.preset){String old=e.getAsString();if(old.equals("Minecraft")||old.equals("Mono"))e=new com.google.gson.JsonPrimitive("Обычная");}
                            st.load(e);
                        }
                    }
                }
                if (m instanceof HudModule h) {
                    if (o.has("x")) h.fx = dev.montana.fx.RenderSafety.bounded(o.get("x").getAsFloat(),h.fx,0,1);
                    if (o.has("y")) h.fy = dev.montana.fx.RenderSafety.bounded(o.get("y").getAsFloat(),h.fy,0,1);
                    if (o.has("scale")) h.scale = dev.montana.fx.RenderSafety.bounded(o.get("scale").getAsFloat(),h.scale,.25f,4);
                }
                if (o.has("enabled")) m.setEnabledSilent(!transientModule(m) && o.get("enabled").getAsBoolean());
            } catch (Exception ex) {
                Montana.LOG.warn("Config: failed to apply module " + m.name, ex);
            }
        }
        // Older configs stored each indicator independently; preserve their visibility on upgrade.
        if (!mods.has("HUD Indicators")) {
            var group = ModuleManager.get(dev.montana.hud.HudIndicators.class);
            boolean any = false;
            for (String name : dev.montana.hud.HudIndicators.NAMES) {
                Module child = ModuleManager.get(name);
                if (child != null && child.isEnabled()) { any = true; break; }
            }
            if (group != null) group.setEnabledSilent(any);
        }
    }

    private static boolean writeAtomic(Path target, String contents) {
        Path temp = null;
        try {
            if(contents.getBytes(StandardCharsets.UTF_8).length>dev.montana.util.ConfigCodec.MAX_RAW)throw new IOException("Config exceeds 2 MiB");
            Files.createDirectories(target.getParent());
            temp = Files.createTempFile(target.getParent(), ".montana-", ".tmp");
            Files.writeString(temp, contents, StandardCharsets.UTF_8);
            try { Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING); }
            return true;
        } catch (IOException e) {
            Montana.LOG.warn("Config write failed: " + target, e);
            return false;
        } finally {
            if (temp != null) try { Files.deleteIfExists(temp); } catch (IOException ignored) {}
        }
    }

    public static boolean save(String name) {
        boolean ok = writeAtomic(file(name), GSON.toJson(serialize()));
        if (ok && sanitize(name).equals(current)) autosaveAllowed = true;
        return ok;
    }

    public static void activateSaved(String name) { current = sanitize(name); autosaveAllowed = true; }

    public static boolean load(String name) {
        Path f = file(name);
        if (!Files.exists(f)) return false;
        try{if(Files.size(f)>2*1024*1024)return false;}catch(IOException e){return false;}
        try {
            JsonObject root = JsonParser.parseString(dev.montana.util.ConfigCodec.read(f,dev.montana.util.ConfigCodec.MAX_RAW)).getAsJsonObject();
            if (!root.has("modules") || !root.get("modules").isJsonObject()) throw new IllegalArgumentException("Missing modules");
            apply(root);
            current = sanitize(name);
            autosaveAllowed = true;
            return true;
        } catch (Exception e) {
            Montana.LOG.warn("Config load failed", e);
            return false;
        }
    }

    public static boolean delete(String name) {
        try { return Files.deleteIfExists(file(name)); }
        catch (IOException e) { Montana.LOG.warn("Config delete failed", e); return false; }
    }

    /** Export an existing file without changing active settings. */
    public static String exportFile(String name) {
        try {
            JsonObject root = JsonParser.parseString(dev.montana.util.ConfigCodec.read(file(name),dev.montana.util.ConfigCodec.MAX_RAW)).getAsJsonObject();
            if (!root.has("modules") || !root.get("modules").isJsonObject()) return null;
            return "MV1:" + Base64.getEncoder().encodeToString(root.toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { Montana.LOG.warn("Config export failed", e); return null; }
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try {
            Files.createDirectories(dir());
            try (Stream<Path> s = Files.list(dir())) {
                s.filter(p -> p.toString().endsWith(".json")).sorted().forEach(p -> {
                    String n = p.getFileName().toString();
                    out.add(n.substring(0, n.length() - 5));
                });
            }
        } catch (IOException ignored) {
        }
        return out;
    }

    // ---- share codes: MV2-<base64url(deflate(json))>, the whole config travels inside the code
    public static final String CODE_PREFIX = "MV2-";

    private static String encode(JsonObject root, String name) {
        try {
            JsonObject r = root.deepCopy();
            r.addProperty("name", sanitize(name));
            return dev.montana.util.ConfigCodec.encode(r.toString());
        } catch (Exception e) { Montana.LOG.warn("Config code failed", e); return null; }
    }

    private static JsonObject decode(String s) throws Exception {
        String json=dev.montana.util.ConfigCodec.decode(s);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!root.has("modules") || !root.get("modules").isJsonObject()) throw new IllegalArgumentException("Missing modules");
        return root;
    }

    /** Code of a saved config file (does not touch current settings). */
    public static String shareCode(String name) {
        try {
            JsonObject root = JsonParser.parseString(dev.montana.util.ConfigCodec.read(file(name),dev.montana.util.ConfigCodec.MAX_RAW)).getAsJsonObject();
            return encode(root, name);
        } catch (Exception e) { Montana.LOG.warn("Config export failed", e); return null; }
    }

    /** Code of what is enabled right now. */
    public static String shareCurrentCode() { return encode(serialize(), current); }

    /** Paste a friend's code: saves it as a new config, loads and activates it. Returns the config name or null. */
    public static String installCode(String code) {
        try {
            if (code == null || code.isBlank()) return null;
            JsonObject root = decode(code);
            String base = sanitize(root.has("name") ? root.get("name").getAsString() : "Конфиг друга");
            if(base.codePointCount(0,base.length())>48)base=base.substring(0,base.offsetByCodePoints(0,48));
            root.remove("name");
            String name = base;
            for(int i=2;Files.exists(file(name));i++){if(i>10000)throw new IOException("Too many duplicate config names");name=base+" "+i;}
            if (!writeAtomic(file(name), GSON.toJson(root))) return null;
            if (!load(name)) return null;
            saveState();
            return name;
        } catch (Exception e) { Montana.LOG.warn("Config code import failed", e); return null; }
    }

    /** Строка для обмена конфигом (копируется в буфер обмена). */
    public static String exportString() {
        return "MV1:" + Base64.getEncoder().encodeToString(serialize().toString().getBytes(StandardCharsets.UTF_8));
    }

    public static boolean importString(String s) {
        try {
            JsonObject root = decode(s);
            apply(root);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ---- состояние клиента (какой конфиг активен)
    public static void loadStartup() {
        Path st = Montana.dir().resolve("state.json");
        try {
            if (Files.exists(st)) {
                JsonObject o = JsonParser.parseString(dev.montana.util.ConfigCodec.read(st,16384)).getAsJsonObject();
                if (o.has("config")) current = o.get("config").getAsString();
            }
        } catch (Exception ignored) {
        }
        current = sanitize(current);
        if (!load(current)) {
            if (Files.exists(file(current))) {
                // Preserve a malformed or unreadable file instead of silently overwriting it.
                autosaveAllowed = false;
                Montana.LOG.warn("Autosave disabled to preserve unreadable config: " + current);
            } else {
                current = "default";
                if (Files.exists(file(current))) { if (!load(current)) autosaveAllowed = false; }
                else save(current);
            }
        }
    }

    public static void saveState() {
        JsonObject o = new JsonObject();
        o.addProperty("config", current);
        writeAtomic(Montana.dir().resolve("state.json"), o.toString());
        if (autosaveAllowed) save(current);
    }
}
