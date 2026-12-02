package com.azzurone.quests.quests;

import com.azzurone.quests.config.QuestConfig;
import com.azzurone.quests.generation.QuestCatalog;
import com.azzurone.quests.rewards.RewardService;
import com.azzurone.quests.storage.QuestStorage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Items;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public final class QuestManager {
    private final MinecraftServer server;
    private QuestConfig config;
    private final QuestStorage storage;
    private QuestCatalog catalog;
    private final RewardService rewards = new RewardService();
    private long ticks;

    public QuestManager(MinecraftServer server, QuestConfig config, QuestStorage storage, QuestCatalog catalog) {
        this.server = server;
        this.config = config;
        this.storage = storage;
        this.catalog = catalog;
    }

    public void load() throws IOException { storage.load(); }
    public void save() {
        try { storage.save(); }
        catch (IOException e) { throw new IllegalStateException("Quest data could not be saved", e); }
    }
    public PlayerQuestData data(ServerPlayer player) {
        PlayerQuestData data = storage.get(player.getUUID());
        normalize(data);
        return data;
    }
    private void normalize(PlayerQuestData data) {
        if (data.available == null) data.available = new ArrayList<>();
        if (data.active == null) data.active = new ArrayList<>();
        if (data.completed == null) data.completed = new ArrayList<>();
        if (data.recentDefinitions == null) data.recentDefinitions = new ArrayDeque<>();
    }

    public void ensureOffersForOnlinePlayers() {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) ensureOffers(player);
    }
    public void ensureOffers(ServerPlayer player) {
        PlayerQuestData data = data(player);
        ensureDaily(player, data);
        long now = System.currentTimeMillis();
        long interval = Math.max(1, config.generationIntervalMinutes) * 60_000L;
        if (data.lastGenerationAt == 0) {
            generateUntilFull(player, data);
            save();
        } else if (now - data.lastGenerationAt >= interval) {
            // Only unaccepted offers rotate. Active/completed quests remain untouched.
            data.available.clear();
            generateUntilFull(player, data);
            save();
        }
    }
    public void generateNow(ServerPlayer player) {
        PlayerQuestData data = data(player);
        data.available.clear();
        generateUntilFull(player, data);
        save();
    }

    // The source datapack used 1,728,000 online player ticks, so this pauses while the player is offline.
    private static final long DAILY_PERIOD_TICKS = 1_728_000L;
    private void ensureDaily(ServerPlayer player, PlayerQuestData data) {
        if (data.dailyQuest == null || data.dailyTicksRemaining <= 0) {
            createDaily(data, System.currentTimeMillis());
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "[Azzurone's Quests] Your daily challenge is ready. Use /quests daily."));
            save();
        }
    }
    private void createDaily(PlayerQuestData data, long now) {
        int choice = ThreadLocalRandom.current().nextInt(3);
        String key, title, description, target;
        QuestType type;
        int base;
        if (choice == 0) {
            key = "daily_oak"; title = "Timber for the Settlement";
            description = "Collect {n} oak logs."; target = "minecraft:oak_log";
            type = QuestType.COLLECTION; base = 32;
        } else if (choice == 1) {
            key = "daily_wheat"; title = "A Good Harvest";
            description = "Collect {n} wheat."; target = "minecraft:wheat";
            type = QuestType.COLLECTION; base = 24;
        } else {
            key = "daily_zombie"; title = "Night Watch";
            description = "Defeat {n} zombies."; target = "minecraft:zombie";
            type = QuestType.HUNTING; base = 8;
        }
        int amount = (int) Math.ceil(base * (100.0 + Math.max(0, data.dailyLevel)) / 100.0);
        QuestDefinition definition = new QuestDefinition(key, title, description, type,
                QuestDifficulty.EASY, target, amount, List.of(), false, 1);
        QuestInstance quest = QuestInstance.create(definition, now, 0, 0);
        quest.required = amount;
        quest.description = description.replace("{n}", Integer.toString(amount));
        data.dailyQuest = quest;
        data.dailyAccepted = false;
        data.dailyCompleted = false;
        data.dailyTicksRemaining = DAILY_PERIOD_TICKS;
        data.lastDailyRefreshAt = now;
    }
    public QuestInstance daily(ServerPlayer player) {
        PlayerQuestData data = data(player);
        ensureDaily(player, data);
        return data.dailyQuest;
    }
    public boolean acceptDaily(ServerPlayer player) {
        PlayerQuestData data = data(player);
        ensureDaily(player, data);
        if (data.dailyAccepted || data.dailyCompleted || data.dailyQuest == null) return false;
        if (data.active.size() >= config.maxActiveQuests) return false;
        data.dailyAccepted = true;
        data.dailyQuest.acceptedAt = System.currentTimeMillis();
        data.dailyQuest.baselineStat = readStat(player, data.dailyQuest);
        data.dailyQuest.progress = 0;
        save();
        return true;
    }
    public boolean rerollDaily(ServerPlayer player) {
        PlayerQuestData data = data(player);
        ensureDaily(player, data);
        if (data.dailyAccepted || data.dailyCompleted || data.dailyQuest == null) return false;
        int cost = Math.max(0, config.dailyRerollDiamondCost);
        if (player.getInventory().countItem(Items.DIAMOND) < cost) return false;
        int remaining = cost;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            var stack = player.getInventory().getItem(slot);
            if (stack.is(Items.DIAMOND)) {
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
        }
        createDaily(data, System.currentTimeMillis());
        save();
        return true;
    }
    private void tickDaily(ServerPlayer player, PlayerQuestData data, long now) {
        if (data.dailyTicksRemaining > 0) data.dailyTicksRemaining--;
        if (data.dailyTicksRemaining <= 0) {
            createDaily(data, now);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "[Azzurone's Quests] Your daily challenge has refreshed."));
            save();
            return;
        }
        if (!data.dailyAccepted || data.dailyCompleted || data.dailyQuest == null) return;
        QuestInstance quest = data.dailyQuest;
        quest.progress = (int) Math.min(Integer.MAX_VALUE,
                Math.max(0, readStat(player, quest) - quest.baselineStat));
        if (quest.progress >= quest.required) {
            String kind = quest.definitionKey.equals("daily_oak") ? "oak"
                    : quest.definitionKey.equals("daily_wheat") ? "wheat" : "zombie";
            data.dailyCompleted = true;
            data.dailyAccepted = false;
            data.dailyLevel++;
            quest.completedAt = now;
            quest.rewardClaimed = true;
            save(); // Persist the one-time claim before delivering its bundle.
            rewards.grantDaily(player, kind);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "[Azzurone's Quests] Daily challenge completed! Original datapack rewards delivered. Daily targets increase by 1% per completion."));
            save();
        }
    }

    private void generateUntilFull(ServerPlayer player, PlayerQuestData data) {
        normalize(data);
        int attempts = 0;
        int limit = Math.max(1, config.maxAvailableQuests);
        while (data.available.size() < limit && attempts++ <= catalog.all().size()) {
            QuestDefinition definition = choose(data);
            if (definition == null) break;
            long now = System.currentTimeMillis();
            QuestInstance quest = QuestInstance.create(definition, now, 0,
                    config.deadlineMillis(definition.difficulty().name()));
            quest.required = randomize(definition.amount());
            quest.description = quest.description.replace("{n}", Integer.toString(quest.required));
            data.available.add(quest);
            remember(data, definition.key());
        }
        data.lastGenerationAt = System.currentTimeMillis();
    }
    private int randomize(int base) {
        if (base <= 1) return base;
        return Math.max(1, (int) Math.round(base * ThreadLocalRandom.current().nextDouble(0.85, 1.16)));
    }
    private QuestDefinition choose(PlayerQuestData data) {
        List<QuestDefinition> eligible = new ArrayList<>();
        for (QuestDefinition definition : catalog.all()) {
            if (!data.recentDefinitions.contains(definition.key())
                    && data.available.stream().noneMatch(q -> q.definitionKey.equals(definition.key()))
                    && data.active.stream().noneMatch(q -> q.definitionKey.equals(definition.key()))) eligible.add(definition);
        }
        if (eligible.isEmpty()) {
            for (QuestDefinition definition : catalog.all()) {
                if (data.available.stream().noneMatch(q -> q.definitionKey.equals(definition.key()))
                        && data.active.stream().noneMatch(q -> q.definitionKey.equals(definition.key()))) eligible.add(definition);
            }
        }
        if (eligible.isEmpty()) return null;
        long total = 0;
        for (QuestDefinition definition : eligible) total += questWeight(definition);
        if (total <= 0) return eligible.get(ThreadLocalRandom.current().nextInt(eligible.size()));
        long roll = ThreadLocalRandom.current().nextLong(total);
        for (QuestDefinition definition : eligible) {
            roll -= questWeight(definition);
            if (roll < 0) return definition;
        }
        return eligible.get(0);
    }
    private long questWeight(QuestDefinition definition) {
        int category = Math.max(0, config.categoryWeights.getOrDefault(definition.type().name(), 1));
        int difficulty = Math.max(0, config.difficultyWeights.getOrDefault(definition.difficulty().name(), 1));
        return (long) Math.max(1, definition.weight()) * category * difficulty;
    }
    private void remember(PlayerQuestData data, String key) {
        data.recentDefinitions.addLast(key);
        while (data.recentDefinitions.size() > Math.max(1, config.historySize)) data.recentDefinitions.removeFirst();
    }

    public QuestInstance find(List<QuestInstance> quests, String id) {
        if (id == null) return null;
        return quests.stream().filter(q -> q.id.equals(id) || q.id.startsWith(id)).findFirst().orElse(null);
    }
    public boolean accept(ServerPlayer player, String id) {
        PlayerQuestData data = data(player);
        if (data.active.size() >= config.maxActiveQuests) return false;
        QuestInstance quest = find(data.available, id);
        if (quest == null) return false;
        data.available.remove(quest);
        quest.acceptedAt = System.currentTimeMillis();
        quest.minimumCompleteAt = quest.acceptedAt + config.minimumMillis(quest.difficulty, quest.isBuilding(), quest.definitionKey);
        quest.deadlineAt = quest.acceptedAt + config.deadlineMillis(quest.difficulty);
        quest.baselineStat = readStat(player, quest);
        quest.progress = 0;
        quest.completedAt = 0;
        quest.submitted = false;
        quest.approved = false;
        quest.rewardClaimed = false;
        data.active.add(quest);
        generateUntilFull(player, data);
        save();
        return true;
    }
    public boolean reject(ServerPlayer player, String id) {
        PlayerQuestData data = data(player);
        QuestInstance quest = find(data.available, id);
        if (quest == null) return false;
        data.available.remove(quest);
        generateUntilFull(player, data);
        save();
        return true;
    }
    public boolean abandon(ServerPlayer player, String id) {
        PlayerQuestData data = data(player);
        QuestInstance quest = find(data.active, id);
        if (quest == null) return false;
        data.active.remove(quest);
        save();
        return true;
    }
    public boolean reroll(ServerPlayer player) {
        PlayerQuestData data = data(player);
        long now = System.currentTimeMillis();
        if (now < data.nextRerollAt || data.rerollsUsed >= config.rerollsPerDay || data.available.isEmpty()) return false;
        int cost = Math.max(0, config.rerollDiamondCost);
        if (player.getInventory().countItem(Items.DIAMOND) < cost) return false;
        int remaining = cost;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            var stack = player.getInventory().getItem(slot);
            if (stack.is(Items.DIAMOND)) {
                int taken = Math.min(remaining, stack.getCount());
                stack.shrink(taken);
                remaining -= taken;
            }
        }
        data.rerollsUsed++;
        data.nextRerollAt = now + config.rerollCooldownMinutes * 60_000L;
        QuestInstance old = data.available.remove(ThreadLocalRandom.current().nextInt(data.available.size()));
        remember(data, old.definitionKey);
        generateUntilFull(player, data);
        save();
        return true;
    }
    public boolean submit(ServerPlayer player, String id) {
        QuestInstance quest = find(data(player).active, id);
        if (quest == null || !quest.isBuilding() || System.currentTimeMillis() < quest.minimumCompleteAt || quest.submitted) return false;
        quest.submitted = true;
        save();
        return true;
    }
    public boolean adminComplete(UUID playerId, String id) {
        PlayerQuestData data = storage.get(playerId);
        normalize(data);
        QuestInstance quest = find(data.active, id);
        if (quest == null || !quest.isBuilding() || !quest.submitted) return false;
        quest.approved = true;
        quest.completedAt = System.currentTimeMillis();
        data.active.remove(quest);
        data.completed.add(quest);
        save();
        ServerPlayer online = server.getPlayerList().getPlayer(playerId);
        if (online != null) online.sendSystemMessage(net.minecraft.network.chat.Component.literal("Your building quest was approved. Use /quests completed to claim its reward."));
        return true;
    }
    public boolean claim(ServerPlayer player, String id) {
        PlayerQuestData data = data(player);
        QuestInstance quest = find(data.completed, id);
        if (quest == null || quest.rewardClaimed) return false;
        // Persist the claim first to prevent duplicate rewards if the server crashes during delivery.
        quest.rewardClaimed = true;
        save();
        rewards.grant(player, quest);
        save();
        return true;
    }
    public boolean adminReject(UUID playerId, String id) {
        PlayerQuestData data = storage.get(playerId);
        normalize(data);
        QuestInstance quest = find(data.active, id);
        if (quest == null || !quest.isBuilding() || !quest.submitted) return false;
        data.active.remove(quest);
        save();
        ServerPlayer online = server.getPlayerList().getPlayer(playerId);
        if (online != null) online.sendSystemMessage(net.minecraft.network.chat.Component.literal("Your building quest was rejected. You may accept another building quest."));
        return true;
    }
    public void clear(ServerPlayer player) {
        PlayerQuestData data = data(player);
        data.available.clear(); data.active.clear(); data.completed.clear();
        data.dailyQuest = null; data.dailyAccepted = false; data.dailyCompleted = false;
        data.dailyTicksRemaining = DAILY_PERIOD_TICKS; data.lastDailyRefreshAt = 0;
        data.dailyLevel = 0; data.recentDefinitions.clear(); save();
    }
    public void tick() {
        ticks++;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerQuestData data = data(player);
            ensureOffers(player);
            trackTravel(player, data);
            tickDaily(player, data, System.currentTimeMillis());
            Iterator<QuestInstance> iterator = data.active.iterator();
            while (iterator.hasNext()) {
                QuestInstance quest = iterator.next();
                long now = System.currentTimeMillis();
                if (now > quest.deadlineAt) { iterator.remove(); continue; }
                if (quest.isBuilding()) continue;
                quest.progress = (int) Math.min(Integer.MAX_VALUE, Math.max(0, readStat(player, quest) - quest.baselineStat));
                if (quest.progress >= quest.required && now >= quest.minimumCompleteAt) {
                    quest.completedAt = now;
                    iterator.remove();
                    data.completed.add(quest);
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "Quest completed: " + quest.title + ". Use /quests claim " + quest.id.substring(0, 8) + " to collect your reward."));
                }
            }
            if (data.rerollResetAt == 0 || System.currentTimeMillis() >= data.rerollResetAt) {
                data.rerollsUsed = 0;
                data.rerollResetAt = System.currentTimeMillis() + 86_400_000L;
            }
            if (ticks % 1200 == 0) save();
        }
    }
    private void trackTravel(ServerPlayer player, PlayerQuestData data) {
        long x = player.blockPosition().getX(), y = player.blockPosition().getY(), z = player.blockPosition().getZ();
        String dimension = player.level().dimension().identifier().toString();
        if (!data.lastDimension.isEmpty() && data.lastDimension.equals(dimension)) {
            long dx = x - data.travelLastX, dy = y - data.travelLastY, dz = z - data.travelLastZ;
            if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) <= 4) data.travelDistance += (long) Math.sqrt(dx*dx + dy*dy + dz*dz);
        }
        data.travelLastX=x; data.travelLastY=y; data.travelLastZ=z; data.lastDimension=dimension;
    }
    private long readStat(ServerPlayer player, QuestInstance quest) {
        try {
            Identifier id = Identifier.parse(quest.target);
            return switch (QuestType.valueOf(quest.type)) {
                case COLLECTION -> BuiltInRegistries.ITEM.get(id).map(holder -> player.getStats().getValue(Stats.ITEM_PICKED_UP.get(holder.value()))).orElse(0);
                case CRAFTING -> BuiltInRegistries.ITEM.get(id).map(holder -> player.getStats().getValue(Stats.ITEM_CRAFTED.get(holder.value()))).orElse(0);
                case MINING -> BuiltInRegistries.BLOCK.get(id).map(holder -> player.getStats().getValue(Stats.BLOCK_MINED.get(holder.value()))).orElse(0);
                case HUNTING -> BuiltInRegistries.ENTITY_TYPE.get(id).map(holder -> player.getStats().getValue(Stats.ENTITY_KILLED.get(holder.value()))).orElse(0);
                case TRAVEL -> data(player).travelDistance;
                case BUILDING -> 0;
            };
        } catch (Exception ignored) { return 0; }
    }
    public void reloadConfig() throws IOException {
        QuestConfig updated = QuestConfig.load(server.getServerDirectory().resolve("config/azzurones-quests.json"));
        config=updated; catalog=new QuestCatalog(updated);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) ensureOffers(player);
        save();
    }
    public Collection<QuestDefinition> definitions() { return catalog.all(); }
}
