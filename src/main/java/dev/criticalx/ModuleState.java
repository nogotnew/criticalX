package dev.criticalx;

import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

public enum ModuleState {
    HUD("HUD", true, false),
    ARRAY_LIST("ArrayList", true, false),
    COORDS("Coordinates", true, true),
    FPS("FPS Counter", true, true),
    NAMETAGS("Nametags", false, true),
    PLAYER_ESP("Player ESP", false, true),
    CHEST_ESP("Chest ESP", false, true),
    TRACERS("Tracers", false, true),
    ARMOR_HUD("Armor HUD", false, true),
    POTION_HUD("Potion HUD", false, true),
    KEYSTROKES("Keystrokes", false, true),
    AUTO_SPRINT("Auto Sprint", false, true),
    NO_FALL("NoFall", false, true),
    SPEED("Speed", false, true),
    FLY("Fly", false, true),
    SPIDER("Spider", false, true),
    CHEST_STEALER("ChestStealer", false, true),
    NO_INTERACT("No Interact", false, true),
    AUTO_CRIT("Auto Crit", false, true);

    public final String displayName;
    public final boolean defaultEnabled;
    public final boolean showInArrayList;
    public final List<ModuleSetting> settings = new ArrayList<>();
    public boolean enabled;
    public int keyCode = GLFW.GLFW_KEY_UNKNOWN;
    public int mouseButton = -1;
    public boolean wasDown = false;

    ModuleState(String displayName, boolean defaultEnabled, boolean showInArrayList) {
        this.displayName = displayName;
        this.defaultEnabled = defaultEnabled;
        this.showInArrayList = showInArrayList;
        this.enabled = defaultEnabled;
        createSettings();
    }

    private void createSettings() {
        switch (this) {
            case AUTO_CRIT -> {
                settings.add(ModuleSetting.number("Attack range (blocks)", 3.0, 1.0, 6.0, 0.1));
                settings.add(ModuleSetting.number("Target detect range", 5.0, 1.0, 12.0, 0.5));
                settings.add(ModuleSetting.mode("Rotation", "Off", "Silent", "Smooth"));
                settings.add(ModuleSetting.number("Rotation speed", 90, 10, 360, 5));
                settings.add(ModuleSetting.number("Hit delay (ms)", 250, 0, 1000, 25));
            }
            case PLAYER_ESP, NAMETAGS, TRACERS -> {
                settings.add(ModuleSetting.number("Detection range (blocks)", 64, 4, 128, 4));
                settings.add(ModuleSetting.toggle("Show through walls", false));
                settings.add(ModuleSetting.toggle("Show distance", true));
                if (this == NAMETAGS) settings.add(ModuleSetting.number("Scale", 1.0, 0.5, 2.0, 0.1));
            }
            case CHEST_ESP -> {
                settings.add(ModuleSetting.number("Detection range (blocks)", 48, 4, 128, 4));
                settings.add(ModuleSetting.toggle("Show trapped chests", true));
                settings.add(ModuleSetting.toggle("Show ender chests", false));
            }
            case CHEST_STEALER -> {
                settings.add(ModuleSetting.number("Container range (blocks)", 4.5, 1, 6, 0.1));
                settings.add(ModuleSetting.number("Transfer delay (ms)", 100, 0, 1000, 25));
                settings.add(ModuleSetting.toggle("Close when empty", true));
            }
            case SPEED, FLY, SPIDER -> {
                settings.add(ModuleSetting.number("Speed", 1.0, 0.1, 5.0, 0.1));
                settings.add(ModuleSetting.mode("Mode", "Vanilla", "Smooth", "Custom"));
            }
            case NO_INTERACT -> {
                settings.add(ModuleSetting.number("Interaction range", 3.0, 1, 6, 0.1));
                settings.add(ModuleSetting.toggle("Ignore containers", true));
            }
            case AUTO_SPRINT, NO_FALL -> settings.add(ModuleSetting.mode("Mode", "Vanilla", "Legit"));
            default -> {
                settings.add(ModuleSetting.toggle("Show in HUD", true));
                settings.add(ModuleSetting.mode("Display mode", "Default", "Compact"));
            }
        }
    }

    public void toggle() {
        enabled = !enabled;
        CriticalXConfig.save();
    }
}
