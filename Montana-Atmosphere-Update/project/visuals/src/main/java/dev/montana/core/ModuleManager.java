package dev.montana.core;

import dev.montana.Montana;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static final Map<Class<?>, Module> BY_CLASS = new HashMap<>();

    private ModuleManager() {}

    public static <M extends Module> M register(M m) {
        MODULES.add(m);
        BY_CLASS.put(m.getClass(), m);
        return m;
    }

    public static List<Module> all() { return MODULES; }

    @SuppressWarnings("unchecked")
    public static <M extends Module> M get(Class<M> c) { return (M) BY_CLASS.get(c); }

    public static Module get(String name) {
        for (Module m : MODULES) if (m.name.equalsIgnoreCase(name)) return m;
        return null;
    }

    public static List<Module> byCategory(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category == c) out.add(m);
        return out;
    }

    public static void tick() {
        for (int i = 0; i < MODULES.size(); i++) {
            Module m = MODULES.get(i);
            if (m.isEnabled()) {
                try {
                    m.onTick();
                } catch (Throwable t) {
                    Montana.LOG.error("Module tick failed: " + m.name, t);
                }
            }
        }
    }
}
