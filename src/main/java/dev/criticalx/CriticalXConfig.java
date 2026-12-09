package dev.criticalx;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CriticalXConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("criticalx.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private CriticalXConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            for (ModuleState module : ModuleState.values()) {
                if (!root.has(module.name())) continue;
                JsonObject entry = root.getAsJsonObject(module.name());
                if (entry.has("enabled")) module.enabled = entry.get("enabled").getAsBoolean();
                if (entry.has("keyCode")) module.keyCode = entry.get("keyCode").getAsInt();
                if (entry.has("mouseButton")) module.mouseButton = entry.get("mouseButton").getAsInt();

                if (entry.has("settings")) {
                    JsonArray saved = entry.getAsJsonArray("settings");
                    for (int i = 0; i < Math.min(saved.size(), module.settings.size()); i++) {
                        JsonObject item = saved.get(i).getAsJsonObject();
                        ModuleSetting setting = module.settings.get(i);
                        if (setting.type == ModuleSetting.Type.NUMBER && item.has("number"))
                            setting.number = item.get("number").getAsDouble();
                        else if (setting.type == ModuleSetting.Type.MODE && item.has("mode"))
                            setting.modeIndex = Math.max(0, Math.min(setting.modes.length - 1, item.get("mode").getAsInt()));
                        else if (setting.type == ModuleSetting.Type.BOOLEAN && item.has("bool"))
                            setting.bool = item.get("bool").getAsBoolean();
                    }
                }
            }
        } catch (Exception exception) {
            System.err.println("[CriticalX] Could not load config: " + exception.getMessage());
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject root = new JsonObject();
            for (ModuleState module : ModuleState.values()) {
                JsonObject entry = new JsonObject();
                entry.addProperty("enabled", module.enabled);
                entry.addProperty("keyCode", module.keyCode);
                entry.addProperty("mouseButton", module.mouseButton);

                JsonArray settings = new JsonArray();
                for (ModuleSetting setting : module.settings) {
                    JsonObject item = new JsonObject();
                    item.addProperty("name", setting.name);
                    switch (setting.type) {
                        case NUMBER -> item.addProperty("number", setting.number);
                        case MODE -> item.addProperty("mode", setting.modeIndex);
                        case BOOLEAN -> item.addProperty("bool", setting.bool);
                    }
                    settings.add(item);
                }
                entry.add("settings", settings);
                root.add(module.name(), entry);
            }
            Files.writeString(FILE, GSON.toJson(root));
        } catch (IOException exception) {
            System.err.println("[CriticalX] Could not save config: " + exception.getMessage());
        }
    }
}
