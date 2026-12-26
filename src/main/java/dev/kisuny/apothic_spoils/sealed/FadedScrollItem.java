package dev.kisuny.apothic_spoils.sealed;

import dev.kisuny.apothic_spoils.ApothicSpoils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.List;

public class FadedScrollItem extends SealedItem {
    public static final ResourceLocation UNSEALING_TARGET = ApothicSpoils.locate("faded_scroll");

    public FadedScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public ResourceLocation unsealingTarget(ItemStack stack) {
        return UNSEALING_TARGET;
    }

    @Override
    public int color(ItemStack stack) {
        return 0xC8A86B;
    }

    @Override
    public List<ItemStack> closedVariants() {
        return SealedChoice.KINDS.stream().map(this::closed).toList();
    }

    @Override
    public List<ItemStack> rollOptions(ItemStack stack, String kind, LootContext context) {
        return ScrollSealing.rollOptions(kind, context);
    }
}
