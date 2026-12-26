package dev.kisuny.apothic_spoils.network;

import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.kisuny.apothic_spoils.SpoilsRegistry;
import dev.kisuny.apothic_spoils.client.FadedScrollScreen;
import dev.kisuny.apothic_spoils.client.SealedGearReveal;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SealedOpenedPayload(int slot) implements CustomPacketPayload {
    public static final Type<SealedOpenedPayload> TYPE = new Type<>(ApothicSpoils.locate("sealed_opened"));
    public static final StreamCodec<ByteBuf, SealedOpenedPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(SealedOpenedPayload::new, SealedOpenedPayload::slot);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        if (context.player().getInventory().getItem(slot).is(SpoilsRegistry.FADED_SCROLL)) FadedScrollScreen.open(slot);
        else SealedGearReveal.open(slot);
    }
}
