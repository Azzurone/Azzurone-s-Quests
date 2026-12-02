package com.azzurone.quests.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record QuestClosePayload() implements CustomPacketPayload {
    public static final Type<QuestClosePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("azzurones_quests", "quest_close"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuestClosePayload> CODEC =
            StreamCodec.unit(new QuestClosePayload());

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
