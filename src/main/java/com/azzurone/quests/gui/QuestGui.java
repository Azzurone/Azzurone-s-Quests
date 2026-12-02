package com.azzurone.quests.gui;

import com.azzurone.quests.network.QuestNetworking;
import net.minecraft.server.level.ServerPlayer;

/** Server-side entry point for opening the client-rendered quest journal. */
public final class QuestGui {
    private QuestGui() { }

    public static void openMain(ServerPlayer player) {
        QuestNetworking.open(player);
    }
}
