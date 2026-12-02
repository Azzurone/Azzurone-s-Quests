package com.azzurone.quests.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record QuestSyncPayload(String json) implements CustomPacketPayload {
    public static final Type<QuestSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("azzurones_quests", "quest_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuestSyncPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, QuestSyncPayload::json, QuestSyncPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
