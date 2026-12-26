package dev.kisuny.apothic_spoils.client;

import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.kisuny.apothic_spoils.SpoilsRegistry;
import dev.kisuny.apothic_spoils.sealed.SealedChoice;
import dev.kisuny.apothic_spoils.sealed.SealedGearItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = ApothicSpoils.MOD_ID, value = Dist.CLIENT)
public final class SealedItemsClient {
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(SpoilsRegistry.SEALED_GEAR.get(), ApothicSpoils.locate("rarity"), (stack, level, entity, seed) -> SealedGearItem.rank(stack) / 10F);
            ItemProperties.registerGeneric(ApothicSpoils.locate("kind"), (stack, level, entity, seed) -> {
                SealedChoice choice = stack.get(SpoilsRegistry.SEALED_CHOICE);
                return choice == null ? 0F : SealedChoice.KINDS.indexOf(choice.kind()) / 10F;
            });
        });
    }
}
