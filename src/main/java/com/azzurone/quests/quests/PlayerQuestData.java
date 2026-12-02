package com.azzurone.quests.quests;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class PlayerQuestData {
    public List<QuestInstance> available = new ArrayList<>();
    public List<QuestInstance> active = new ArrayList<>();
    public List<QuestInstance> completed = new ArrayList<>();
    public Deque<String> recentDefinitions = new ArrayDeque<>();
    public int dailyLevel;
    public int rerollsUsed;
    public QuestInstance dailyQuest;
    public boolean dailyAccepted;
    public boolean dailyCompleted;
    public long dailyTicksRemaining = 1_728_000L;
    public long rerollResetAt;
    public long nextRerollAt;
    public long lastGenerationAt;
    public long lastDailyRefreshAt;
    public long travelLastX, travelLastY, travelLastZ, travelDistance;
    public String lastDimension = "";
}
