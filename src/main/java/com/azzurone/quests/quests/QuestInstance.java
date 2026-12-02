package com.azzurone.quests.quests;
import java.util.UUID;
public final class QuestInstance {
    public String id, definitionKey, title, description, type, difficulty, target;
    public int required, progress;
    public long generatedAt, acceptedAt, minimumCompleteAt, deadlineAt, completedAt;
    public long baselineStat;
    public boolean submitted, approved, rejected, rewardClaimed;
    public String rewardJson;
    public QuestInstance() { }
    public static QuestInstance create(QuestDefinition d, long now, long minMillis, long deadlineMillis) {
        QuestInstance q = new QuestInstance(); q.id = UUID.randomUUID().toString(); q.definitionKey=d.key();
        q.title=d.title(); q.description=d.description(); q.type=d.type().name(); q.difficulty=d.difficulty().name();
        q.target=d.target(); q.required=d.amount(); q.generatedAt=now; q.rewardJson=d.rewards().toString();
        q.minimumCompleteAt=now+minMillis; q.deadlineAt=now+deadlineMillis; q.rewardJson=new com.google.gson.Gson().toJson(d.rewards()); return q;
    }
    public boolean isBuilding() { return "BUILDING".equals(type); }
    public boolean isComplete() { return isBuilding() ? approved : progress >= required && completedAt > 0; }
    public long remainingMillis(long now) { return Math.max(0, deadlineAt-now); }
}
