package com.elder.health.common.enums;

public enum RiskLevel {
    BLUE(30), YELLOW(60), RED(90);

    private final int score;

    RiskLevel(int score) {
        this.score = score;
    }

    public static int scoreOf(String code) {
        for (RiskLevel level : values()) {
            if (level.name().equals(code)) {
                return level.score;
            }
        }
        return 0;
    }
}
