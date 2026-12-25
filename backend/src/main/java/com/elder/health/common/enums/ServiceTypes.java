package com.elder.health.common.enums;

public final class ServiceTypes {
    private ServiceTypes() {}

    public static String normalize(String type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case "ERRAND" -> "SHOPPING";
            case "ACCOMPANY" -> "ESCORT";
            case "CLEANING" -> "CLEAN";
            default -> type;
        };
    }
}
