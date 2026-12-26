package dev.kisuny.apothic_spoils.sealed;

import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.Apotheosis;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.loot.RarityRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.ArrayList;
import java.util.List;

public class SealedGearItem extends SealedItem {
    public static final List<String> RARITIES = List.of("uncommon", "rare", "epic", "mythic");

    public SealedGearItem(Properties properties) {
        super(properties);
    }

    public static int rank(ItemStack stack) {
        return Math.max(0, RARITIES.indexOf(AffixHelper.getRarity(stack).getId().getPath()));
    }

    @Override
    public ResourceLocation unsealingTarget(ItemStack stack) {
        return AffixHelper.getRarity(stack).getId();
    }

    @Override
    public int color(ItemStack stack) {
        return AffixHelper.getRarity(stack).getOptional().map(rarity -> rarity.color().getValue()).orElse(0xFFFFFF);
    }

    @Override
    public List<ItemStack> closedVariants() {
        List<ItemStack> variants = new ArrayList<>();
        for (String rarity : RARITIES) {
            for (GearGroup group : GearGroup.values()) {
                ItemStack stack = closed(group.id());
                stack.set(Apoth.Components.RARITY, RarityRegistry.INSTANCE.holder(Apotheosis.loc(rarity)));
                variants.add(stack);
            }
        }
        return variants;
    }

    @Override
    public List<ItemStack> rollOptions(ItemStack stack, String kind, LootContext context) {
        return GearSealing.rollOptions(kind, AffixHelper.getRarity(stack).get(), context);
    }
}
