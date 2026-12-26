package dev.kisuny.apothic_spoils.compat;

import com.alessandro.astages.engine.loot.ALootProcessor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.ArrayList;
import java.util.List;

public final class AStagesCompat {
    public static boolean isRestricted(ItemStack stack, LootContext context) {
        List<ItemStack> loot = new ArrayList<>(List.of(stack));
        ALootProcessor.apply(loot.listIterator(), context);
        return loot.isEmpty() || loot.getFirst() != stack;
    }
}
