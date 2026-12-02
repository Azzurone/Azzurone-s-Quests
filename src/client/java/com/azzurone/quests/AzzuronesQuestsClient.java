package com.azzurone.quests;

import com.azzurone.quests.gui.QuestJournalScreen;
import com.azzurone.quests.network.QuestSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class AzzuronesQuestsClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(QuestSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (context.client().gui.screen() instanceof QuestJournalScreen journal)
                        journal.updateData(payload.json());
                    else
                        context.client().gui.setScreen(new QuestJournalScreen(payload.json()));
                }));
    }
}
