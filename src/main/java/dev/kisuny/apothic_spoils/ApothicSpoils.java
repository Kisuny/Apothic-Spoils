package dev.kisuny.apothic_spoils;

import dev.kisuny.apothic_spoils.network.SealedChosenPayload;
import dev.kisuny.apothic_spoils.network.SealedOpenedPayload;
import dev.kisuny.apothic_spoils.sealed.GearSealing;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(ApothicSpoils.MOD_ID)
public class ApothicSpoils {
    public static final String MOD_ID = "apothic_spoils";

    public ApothicSpoils(IEventBus modEventBus, ModContainer modContainer) {
        SpoilsRegistry.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, SpoilsConfig.SPEC);
        modEventBus.addListener(ApothicSpoils::registerPayloads);
        NeoForge.EVENT_BUS.addListener(GearSealing::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(GearSealing::onBagFound);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(SealedChosenPayload.TYPE, SealedChosenPayload.CODEC, SealedChosenPayload::handle)
                .playToClient(SealedOpenedPayload.TYPE, SealedOpenedPayload.CODEC, SealedOpenedPayload::handle);
    }

    public static ResourceLocation locate(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
