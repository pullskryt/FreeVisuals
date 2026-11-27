package dev.freevisuals.client.config;

import java.util.List;

public record Option(String key, String title, String hint, Kind kind, double initial,
                     double min, double max, double step, List<String> choices) {
    public enum Kind { TOGGLE, RANGE, CHOICE, COLOR }
    public static Option color(String key,String title,int initial){return new Option(key,title,"HEX / RGB",Kind.COLOR,initial,0,0xFFFFFF,1,List.of());}
    public static Option toggle(String key, String title, String hint, boolean initial) {
        return new Option(key, title, hint, Kind.TOGGLE, initial ? 1 : 0, 0, 1, 1, List.of());
    }
    public static Option range(String key, String title, String hint, double initial, double min, double max, double step) {
        return new Option(key, title, hint, Kind.RANGE, initial, min, max, step, List.of());
    }
    public static Option choice(String key, String title, String hint, int initial, String... choices) {
        return new Option(key, title, hint, Kind.CHOICE, initial, 0, choices.length - 1, 1, List.of(choices));
    }
    public double validate(double value) {
        if (!Double.isFinite(value)) return initial;
        return Math.max(min, Math.min(max, Math.round(value / step) * step));
    }
}
