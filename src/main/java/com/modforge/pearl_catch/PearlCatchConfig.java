package com.modforge.pearl_catch;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class PearlCatchConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
        .getConfigDir()
        .resolve("pearl_catch.json");

    public boolean enabled = true;
    public boolean autoComboOnPearlThrow = true;
    public int delayTicks = 1;
    public boolean elytraMidAirMode = true;
    public boolean autoReturnSlot = true;
    public boolean showHud = true;

    public static PearlCatchConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
                PearlCatchConfig loaded = GSON.fromJson(raw, PearlCatchConfig.class);
                if (loaded != null) {
                    loaded.delayTicks = Math.max(0, Math.min(5, loaded.delayTicks));
                    return loaded;
                }
            } catch (Exception ignored) {
            }
        }
        PearlCatchConfig defaults = new PearlCatchConfig();
        defaults.save();
        return defaults;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}