package com.fiscaloracle.app;

enum ForecastOutcome {
    HIT("hit", "Сбылось"),
    ALMOST("almost", "Почти"),
    MISS("miss", "Мимо кассы");

    final String key;
    private final String label;

    ForecastOutcome(String key, String label) {
        this.key = key;
        this.label = label;
    }

    String title(AppLanguage language) { return language.text(label); }

    static ForecastOutcome fromKey(String key) {
        for (ForecastOutcome outcome : values()) if (outcome.key.equals(key)) return outcome;
        return null;
    }
}
