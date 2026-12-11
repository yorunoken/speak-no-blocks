package com.yorunoken.speakNoBlocks.network;

import com.yorunoken.speakNoBlocks.SpeakNoBlocks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

public record VoicePacketPayload(List<String> blockIds) implements CustomPacketPayload {
    public static final Type<VoicePacketPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SpeakNoBlocks.MOD_ID, "block_ids"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VoicePacketPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()),
            VoicePacketPayload::blockIds,
            VoicePacketPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
