package dev.kisuny.apothic_spoils.sealed;

import dev.kisuny.apothic_spoils.SpoilsConfig;
import dev.kisuny.apothic_spoils.SpoilsRegistry;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class ScrollSealing {
    public static void sealLoot(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (SpoilsConfig.FADE_BOOKS.get()) loot.replaceAll(stack -> stack.is(Items.ENCHANTED_BOOK) ? seal(stack, context) : stack);
    }

    private static ItemStack seal(ItemStack book, LootContext context) {
        ItemEnchantments found = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (found.isEmpty() || UnsealingRecipe.find(context.getLevel().getRecipeManager(), FadedScrollItem.UNSEALING_TARGET).isEmpty()) return book;
        return SpoilsRegistry.FADED_SCROLL.get().closed(theme(found.keySet().iterator().next()));
    }

    public static List<ItemStack> rollOptions(String kind, LootContext context) {
        List<Holder<Enchantment>> random = Util.toShuffledList(context.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getOrCreateTag(EnchantmentTags.ON_RANDOM_LOOT).stream()
                .filter(enchantment -> !enchantment.is(EnchantmentTags.CURSE) && !SpoilsConfig.isBlacklisted(enchantment)), context.getRandom());
        Set<Holder<Enchantment>> picked = new LinkedHashSet<>();
        random.stream().filter(enchantment -> theme(enchantment).equals(kind)).forEach(picked::add);
        picked.addAll(random);
        return picked.stream().limit(SealedChoice.OPTION_COUNT).map(enchantment -> randomLevelBook(enchantment, context)).toList();
    }

    private static ItemStack randomLevelBook(Holder<Enchantment> enchantment, LootContext context) {
        return EnchantRandomlyFunction.randomEnchantment().withEnchantment(enchantment).build().apply(new ItemStack(Items.BOOK), context);
    }

    private static String theme(Holder<Enchantment> enchantment) {
        List<GearGroup> groups = Arrays.stream(GearGroup.values()).filter(group -> group.accepts(enchantment)).toList();
        return groups.size() == 1 ? groups.getFirst().id() : "any";
    }
}
