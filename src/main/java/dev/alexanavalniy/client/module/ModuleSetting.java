package dev.alexanavalniy.client.module;

import java.util.List;
import java.util.Locale;

/** A small typed setting model shared by modules, config persistence and ClickGUI. */
public final class ModuleSetting {
    public enum Type { BOOLEAN, INTEGER, DECIMAL, MODE }

    private final String id;
    private final String name;
    private final String description;
    private final Type type;
    private final double minimum;
    private final double maximum;
    private final double step;
    private final List<String> modes;
    private Object value;

    private ModuleSetting(String id, String name, String description, Type type,
                          Object value, double minimum, double maximum, double step,
                          List<String> modes) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.type = type;
        this.value = value;
        this.minimum = minimum;
        this.maximum = maximum;
        this.step = step;
        this.modes = modes;
    }

    public static ModuleSetting bool(String id, String name, String description, boolean value) {
        return new ModuleSetting(id, name, description, Type.BOOLEAN, value, 0, 1, 1, List.of());
    }

    public static ModuleSetting integer(String id, String name, String description,
                                        int value, int min, int max, int step) {
        return new ModuleSetting(id, name, description, Type.INTEGER, value, min, max, step, List.of());
    }

    public static ModuleSetting decimal(String id, String name, String description,
                                        double value, double min, double max, double step) {
        return new ModuleSetting(id, name, description, Type.DECIMAL, value, min, max, step, List.of());
    }

    public static ModuleSetting mode(String id, String name, String description,
                                     String value, String... modes) {
        List<String> values = List.of(modes);
        String initial = values.contains(value) ? value : values.getFirst();
        return new ModuleSetting(id, name, description, Type.MODE, initial, 0,
                Math.max(0, values.size() - 1), 1, values);
    }

    public String id() { return id; }
    public String name() { return name; }
    public String description() { return description; }
    public Type type() { return type; }
    public Object value() { return value; }
    public boolean booleanValue() { return (boolean) value; }
    public int intValue() { return ((Number) value).intValue(); }
    public double doubleValue() { return ((Number) value).doubleValue(); }
    public String stringValue() { return String.valueOf(value); }

    public void setBoolean(boolean next) {
        if (type == Type.BOOLEAN) value = next;
    }

    public void setNumber(double next) {
        if (type != Type.INTEGER && type != Type.DECIMAL) return;
        double bounded = Math.max(minimum, Math.min(maximum, next));
        double stepped = minimum + Math.round((bounded - minimum) / step) * step;
        stepped = Math.max(minimum, Math.min(maximum, stepped));
        value = type == Type.INTEGER ? (int) Math.round(stepped) : stepped;
    }

    public void setMode(String next) {
        if (type == Type.MODE && modes.contains(next)) value = next;
    }

    public void adjust(int direction) {
        if (type == Type.BOOLEAN) {
            setBoolean(!booleanValue());
        } else if (type == Type.INTEGER || type == Type.DECIMAL) {
            setNumber(doubleValue() + step * direction);
        } else if (type == Type.MODE && !modes.isEmpty()) {
            int index = modes.indexOf(stringValue());
            setMode(modes.get(Math.floorMod(index + direction, modes.size())));
        }
    }

    public String displayValue() {
        return switch (type) {
            case BOOLEAN -> booleanValue() ? "ON" : "OFF";
            case INTEGER -> Integer.toString(intValue());
            case DECIMAL -> String.format(Locale.ROOT, "%.2f", doubleValue());
            case MODE -> stringValue().toUpperCase(Locale.ROOT);
        };
    }

    public String serialize() { return String.valueOf(value); }

    public void deserialize(String raw) {
        try {
            switch (type) {
                case BOOLEAN -> setBoolean(Boolean.parseBoolean(raw));
                case INTEGER, DECIMAL -> setNumber(Double.parseDouble(raw));
                case MODE -> setMode(raw);
            }
        } catch (RuntimeException ignored) {
            // Invalid or outdated config values leave the safe default intact.
        }
    }
}
