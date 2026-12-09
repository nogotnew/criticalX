package dev.criticalx;

public final class ModuleSetting {
    public enum Type { NUMBER, MODE, BOOLEAN }

    public final String name;
    public final Type type;
    public double number;
    public final double min;
    public final double max;
    public final double step;
    public final String[] modes;
    public int modeIndex;
    public boolean bool;

    private ModuleSetting(String name, double value, double min, double max, double step) {
        this.name = name;
        this.type = Type.NUMBER;
        this.number = value;
        this.min = min;
        this.max = max;
        this.step = step;
        this.modes = new String[0];
    }

    private ModuleSetting(String name, String[] modes, int selected) {
        this.name = name;
        this.type = Type.MODE;
        this.modes = modes;
        this.modeIndex = selected;
        this.min = 0;
        this.max = modes.length - 1;
        this.step = 1;
    }

    private ModuleSetting(String name, boolean value) {
        this.name = name;
        this.type = Type.BOOLEAN;
        this.bool = value;
        this.modes = new String[0];
        this.min = 0;
        this.max = 1;
        this.step = 1;
    }

    public static ModuleSetting number(String name, double value, double min, double max, double step) {
        return new ModuleSetting(name, value, min, max, step);
    }

    public static ModuleSetting mode(String name, String... modes) {
        return new ModuleSetting(name, modes, 0);
    }

    public static ModuleSetting toggle(String name, boolean value) {
        return new ModuleSetting(name, value);
    }

    public String displayValue() {
        return switch (type) {
            case NUMBER -> String.format(java.util.Locale.US, "%.2f", number);
            case MODE -> modes.length == 0 ? "-" : modes[modeIndex];
            case BOOLEAN -> bool ? "ON" : "OFF";
        };
    }

    public void adjust(int direction) {
        switch (type) {
            case NUMBER -> number = Math.max(min, Math.min(max, number + step * direction));
            case MODE -> {
                if (modes.length > 0) modeIndex = Math.floorMod(modeIndex + direction, modes.length);
            }
            case BOOLEAN -> bool = !bool;
        }
        CriticalXConfig.save();
    }
}
