package com.azzurone.quests;

import com.azzurone.quests.commands.QuestCommands;
import com.azzurone.quests.config.QuestConfig;
import com.azzurone.quests.generation.QuestCatalog;
import com.azzurone.quests.network.QuestNetworking;
import com.azzurone.quests.quests.QuestManager;
import com.azzurone.quests.storage.QuestStorage;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AzzuronesQuests implements ModInitializer {
    public static final String MOD_ID = "azzurones_quests";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static QuestConfig CONFIG;
    public static QuestManager MANAGER;
    public static QuestStorage STORAGE;

    @Override public void onInitialize() {
        QuestNetworking.initialize();
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            try {
                var configPath = server.getServerDirectory().resolve("config/azzurones-quests.json");
                CONFIG = QuestConfig.load(configPath);
                STORAGE = new QuestStorage(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)
                        .resolve("data/azzurones_quests/players.json"));
                MANAGER = new QuestManager(server, CONFIG, STORAGE, new QuestCatalog(CONFIG));
                MANAGER.load();
                MANAGER.ensureOffersForOnlinePlayers();
                LOGGER.info("Azzurone's Quests loaded for {} saved players", STORAGE.playerCount());
            } catch (Exception e) { throw new IllegalStateException("Could not load Azzurone's Quests", e); }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { if (MANAGER != null) MANAGER.save(); });
        ServerTickEvents.END_SERVER_TICK.register(server -> { if (MANAGER != null) MANAGER.tick(); QuestNetworking.tick(server); });
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                QuestCommands.register(dispatcher));
    }
}
