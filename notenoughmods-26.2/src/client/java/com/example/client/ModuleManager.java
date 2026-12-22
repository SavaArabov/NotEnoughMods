package com.example.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("notenoughmods.properties");

    private ModuleManager() {
    }

    public static void register(Module module) {
        MODULES.add(module);
    }

    public static List<Module> all() {
        return MODULES;
    }

    public static List<String> categories() {
        LinkedHashSet<String> set = new LinkedHashSet<>();
        for (Module m : MODULES) {
            set.add(m.getCategory());
        }
        return new ArrayList<>(set);
    }

    public static void initAll(KeyMapping.Category keyCategory) {
        for (Module m : MODULES) {
            m.init(keyCategory);
        }
    }

    public static void load() {
        Properties props = new Properties();
        if (Files.exists(FILE)) {
            try (InputStream in = Files.newInputStream(FILE)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        for (Module m : MODULES) {
            m.setEnabled(Boolean.parseBoolean(props.getProperty(m.getId(), "true")));
        }
    }

    public static void save() {
        Properties props = new Properties();
        for (Module m : MODULES) {
            props.setProperty(m.getId(), Boolean.toString(m.isEnabled()));
        }
        try (OutputStream out = Files.newOutputStream(FILE)) {
            props.store(out, "Not Enough Mods: module toggles");
        } catch (IOException ignored) {
        }
    }
}
