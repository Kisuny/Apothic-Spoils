package dev.kisuny.apothic_spoils.network;

import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.kisuny.apothic_spoils.sealed.Unsealing;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SealedChosenPayload(int slot, int option) implements CustomPacketPayload {
    public static final Type<SealedChosenPayload> TYPE = new Type<>(ApothicSpoils.locate("sealed_chosen"));
    public static final StreamCodec<ByteBuf, SealedChosenPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SealedChosenPayload::slot,
            ByteBufCodecs.VAR_INT, SealedChosenPayload::option,
            SealedChosenPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        if (!context.player().isSpectator()) Unsealing.choose((ServerPlayer) context.player(), slot, option);
    }
}
