package ru.visualtune.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Client settings stored in .minecraft/config/visualtune.json. */
public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visualtune.json");
    private static ModConfig instance = defaults();

    public Map<String, Boolean> toggles = new LinkedHashMap<>();
    public Map<String, Double> values = new LinkedHashMap<>();
    public Map<String, Integer> colors = new LinkedHashMap<>();

    private static ModConfig defaults() {
        ModConfig c = new ModConfig();
        putToggleDefaults(c);
        putValueDefaults(c);
        c.colors.put("crosshair_color", 0xFFFF55CC);
        c.colors.put("hit_color", 0xFFFF4E72);
        c.colors.put("sky_color", 0xFF9B79FF);
        c.colors.put("ui_accent", 0xFF9B62FF);
        return c;
    }

    private static void putToggleDefaults(ModConfig c) {
        String[] keys = {
            "custom_crosshair", "tnt_timer", "item_physics", "zoom_enabled",
            "no_damage_tilt", "lower_fire", "lower_shield", "arrow_trajectory",
            "legacy_hits", "target_mark", "stars", "nebula", "milky_way",
            "waves", "no_view_bobbing", "sun_rays", "sun_moon_halo",
            "block_animations", "dynamic_lights", "hit_marker", "keystrokes",
            "fps_counter", "cps_counter", "coordinates", "weather_override",
            "wind_enabled", "saturation_enabled", "sky_tint_enabled"
        };
        for (String key : keys) c.toggles.put(key, false);
        c.toggles.put("zoom_enabled", true);
        c.toggles.put("custom_crosshair", true);
        c.toggles.put("no_damage_tilt", true);
        c.toggles.put("no_view_bobbing", false);
        c.toggles.put("hit_marker", true);
        c.toggles.put("fps_counter", false);
    }

    private static void putValueDefaults(ModConfig c) {
        c.values.put("zoom_fov", 28.0);
        c.values.put("crosshair_size", 7.0);
        c.values.put("brightness", 0.5);
        c.values.put("saturation", 1.0);
        c.values.put("wind_strength", 0.4);
        c.values.put("wave_strength", 0.5);
        c.values.put("sun_ray_strength", 0.6);
        c.values.put("halo_strength", 0.5);
        c.values.put("item_bounce", 0.25);
        c.values.put("target_mark_seconds", 15.0);
        c.values.put("weather_mode", 0.0);
        c.values.put("sky_effect_strength", 0.7);
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                ModConfig loaded = GSON.fromJson(Files.readString(FILE), ModConfig.class);
                if (loaded != null) instance = loaded;
            }
        } catch (Exception e) {
            System.err.println("[VisualTune] Could not read config; using defaults: " + e.getMessage());
            instance = defaults();
        }
        instance.ensureDefaults();
        instance.save();
    }

    private void ensureDefaults() {
        ModConfig d = defaults();
        if (toggles == null) toggles = new LinkedHashMap<>();
        if (values == null) values = new LinkedHashMap<>();
        if (colors == null) colors = new LinkedHashMap<>();
        d.toggles.forEach(toggles::putIfAbsent);
        d.values.forEach(values::putIfAbsent);
        d.colors.forEach(colors::putIfAbsent);
    }

    public static ModConfig get() {
        return instance;
    }

    public boolean enabled(String key) {
        return toggles.getOrDefault(key, false);
    }

    public void setEnabled(String key, boolean value) {
        toggles.put(key, value);
        save();
    }

    public double number(String key) {
        return values.getOrDefault(key, 0.0);
    }

    public void setNumber(String key, double value) {
        values.put(key, value);
        save();
    }

    public void setNumberLive(String key, double value) {
        values.put(key, value);
    }

    public int color(String key) {
        return colors.getOrDefault(key, 0xFFFFFFFF);
    }

    public void setColor(String key, int argb) {
        colors.put(key, argb);
        save();
    }

    public void setColorLive(String key, int argb) {
        colors.put(key, argb);
    }

    public synchronized void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException e) {
            System.err.println("[VisualTune] Could not save config: " + e.getMessage());
        }
    }
}
