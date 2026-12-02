package com.azzurone.quests.network;

import com.azzurone.quests.AzzuronesQuests;
import com.azzurone.quests.quests.PlayerQuestData;
import com.azzurone.quests.quests.QuestInstance;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import java.util.List;

public final class QuestNetworking {
    private static final Set<UUID> VIEWERS = ConcurrentHashMap.newKeySet();
    private static int tickCounter;
    private QuestNetworking() { }

    public static void initialize() {
        PayloadTypeRegistry.clientboundPlay().register(QuestSyncPayload.TYPE, QuestSyncPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(QuestActionPayload.TYPE, QuestActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(QuestClosePayload.TYPE, QuestClosePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(QuestClosePayload.TYPE, (payload, context) ->
                VIEWERS.remove(context.player().getUUID()));
        ServerPlayNetworking.registerGlobalReceiver(QuestActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (AzzuronesQuests.MANAGER == null) return;
            String id = payload.questId();
            switch (payload.action()) {
                case "accept" -> AzzuronesQuests.MANAGER.accept(player, id);
                case "reject" -> AzzuronesQuests.MANAGER.reject(player, id);
                case "abandon" -> AzzuronesQuests.MANAGER.abandon(player, id);
                case "submit" -> AzzuronesQuests.MANAGER.submit(player, id);
                case "claim" -> AzzuronesQuests.MANAGER.claim(player, id);
                case "reroll" -> AzzuronesQuests.MANAGER.reroll(player);
                case "daily_accept" -> AzzuronesQuests.MANAGER.acceptDaily(player);
                case "daily_reroll" -> AzzuronesQuests.MANAGER.rerollDaily(player);
                default -> { return; }
            }
            sendSnapshot(player);
        });
    }

    public static void open(ServerPlayer player) {
        VIEWERS.add(player.getUUID());
        sendSnapshot(player);
    }

    /** Refresh only clients that currently have the journal open. */
    public static void tick(MinecraftServer server) {
        if (++tickCounter < 20) return;
        tickCounter = 0;
        VIEWERS.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (UUID id : VIEWERS) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) sendSnapshot(player);
        }
    }

    public static void sendSnapshot(ServerPlayer player) {
        if (AzzuronesQuests.MANAGER == null) return;
        PlayerQuestData data = AzzuronesQuests.MANAGER.data(player);
        JsonObject root = new JsonObject();
        root.add("available", quests(data.available));
        root.add("active", quests(data.active));
        root.add("completed", quests(data.completed));
        root.addProperty("dailyAccepted", data.dailyAccepted);
        root.addProperty("dailyCompleted", data.dailyCompleted);
        root.addProperty("dailyLevel", data.dailyLevel);
        root.add("daily", quest(data.dailyQuest));
        ServerPlayNetworking.send(player, new QuestSyncPayload(root.toString()));
    }

    private static JsonArray quests(List<QuestInstance> quests) {
        JsonArray result = new JsonArray();
        for (QuestInstance quest : quests) result.add(quest(quest));
        return result;
    }

    private static JsonObject quest(QuestInstance quest) {
        JsonObject item = new JsonObject();
        if (quest == null) return item;
        item.addProperty("id", quest.id);
        item.addProperty("title", safe(quest.title));
        item.addProperty("description", safe(quest.description));
        item.addProperty("type", safe(quest.type));
        item.addProperty("difficulty", safe(quest.difficulty));
        item.addProperty("progress", quest.progress);
        item.addProperty("required", quest.required);
        item.addProperty("reward", safe(quest.rewardJson));
        item.addProperty("building", quest.isBuilding());
        item.addProperty("submitted", quest.submitted);
        item.addProperty("approved", quest.approved);
        item.addProperty("rewardClaimed", quest.rewardClaimed);
        item.addProperty("remaining", quest.remainingMillis(System.currentTimeMillis()));
        return item;
    }

    private static String safe(String value) { return value == null ? "" : value; }
}
