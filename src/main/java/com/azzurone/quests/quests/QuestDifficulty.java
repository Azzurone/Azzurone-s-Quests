package com.azzurone.quests.quests;
public enum QuestDifficulty {
    EASY("Easy", "green"), MEDIUM("Medium", "yellow"), HARD("Hard", "gold"), LEGENDARY("Legendary", "light_purple");
    private final String display, color;
    QuestDifficulty(String display, String color) { this.display = display; this.color = color; }
    public String display() { return display; }
    public String color() { return color; }
}
