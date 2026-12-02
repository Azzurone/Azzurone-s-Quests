package com.azzurone.quests.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class QuestConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public int maxAvailableQuests = 5;
    public int maxActiveQuests = 3;
    public int generationIntervalMinutes = 60;
    public int rerollsPerDay = 2;
    public int rerollCooldownMinutes = 30;
    // Regular quests are free to reroll by default; the original daily reroll still costs diamonds.
    public int rerollDiamondCost = 0;
    public int dailyRerollDiamondCost = 5;
    public int maxQuestDeadlineHours = 168;
    public boolean collectionEnabled = true, huntingEnabled = true, buildingEnabled = true;
    public boolean miningEnabled = true, craftingEnabled = true, travelEnabled = true;
    public Map<String,Integer> difficultyWeights = new LinkedHashMap<>(Map.of(
            "EASY",45,"MEDIUM",30,"HARD",18,"LEGENDARY",7));
    public Map<String,Integer> categoryWeights = new LinkedHashMap<>(Map.of(
            "COLLECTION",30,"HUNTING",20,"BUILDING",10,"MINING",15,"CRAFTING",15,"TRAVEL",10));
    public Map<String,Integer> minimumMinutes = new LinkedHashMap<>(Map.of(
            "EASY",5,"MEDIUM",20,"HARD",60,"LEGENDARY",180));
    public Map<String,Integer> buildingMinimumMinutes = new LinkedHashMap<>(Map.of(
            "EASY",30,"MEDIUM",120,"HARD",360,"LEGENDARY",1440));
    public Map<String,Integer> buildingTemplateMinimumMinutes = new LinkedHashMap<>(Map.of(
            "starter_hut",30,"farmhouse",120,"medieval_house",360,"mansion",720,"castle",1440));
    public Map<String,Integer> deadlineHours = new LinkedHashMap<>(Map.of(
            "EASY",24,"MEDIUM",48,"HARD",96,"LEGENDARY",168));
    public Map<String,Integer> rewardsXp = new LinkedHashMap<>(Map.of(
            "EASY",15,"MEDIUM",35,"HARD",80,"LEGENDARY",180));
    public int historySize = 20;

    public static QuestConfig load(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        if (!Files.exists(path)) {
            QuestConfig config = new QuestConfig();
            config.save(path);
            return config;
        }
        QuestConfig config = GSON.fromJson(Files.readString(path), QuestConfig.class);
        return config == null ? new QuestConfig() : config;
    }
    public void save(Path path) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, GSON.toJson(this));
    }
    public long minimumMillis(String difficulty, boolean building) {
        int minutes = (building ? buildingMinimumMinutes : minimumMinutes).getOrDefault(difficulty, 5);
        return (long) Math.max(0, minutes) * 60_000L;
    }
    public long minimumMillis(String difficulty, boolean building, String definitionKey) {
        int minutes = building
                ? buildingTemplateMinimumMinutes.getOrDefault(definitionKey, buildingMinimumMinutes.getOrDefault(difficulty, 5))
                : minimumMinutes.getOrDefault(difficulty, 5);
        return (long) Math.max(0, minutes) * 60_000L;
    }
    public long deadlineMillis(String difficulty) {
        int hours = deadlineHours.getOrDefault(difficulty, 24);
        return (long) Math.min(Math.max(1, maxQuestDeadlineHours), Math.max(1, hours)) * 3_600_000L;
    }
}
