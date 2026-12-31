package xyz.agmstudio.neobots.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.NotNull;
import xyz.agmstudio.neobots.NeoBots;

public record BotAnimationPacket(int entityId, byte animId) implements CustomPacketPayload {
    public static final Type<BotAnimationPacket> TYPE = new Type<>(NeoBots.rl("bot_animation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BotAnimationPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, BotAnimationPacket::entityId,
            ByteBufCodecs.BYTE, BotAnimationPacket::animId,
            BotAnimationPacket::new
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}