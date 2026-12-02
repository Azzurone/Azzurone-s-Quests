package com.azzurone.quests.quests;
import java.util.List;
public record QuestDefinition(String key, String title, String description, QuestType type,
        QuestDifficulty difficulty, String target, int amount, List<RewardSpec> rewards,
        boolean adminApproval, int weight) {
    public record RewardSpec(String kind, String value, int amount) { }
}
