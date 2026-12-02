package com.azzurone.quests.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record QuestActionPayload(String action, String questId) implements CustomPacketPayload {
    public static final Type<QuestActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("azzurones_quests", "quest_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, QuestActionPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, QuestActionPayload::action,
                    ByteBufCodecs.STRING_UTF8, QuestActionPayload::questId,
                    QuestActionPayload::new
            );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
