package dev.kisuny.apothic_spoils.sealed;

import dev.kisuny.apothic_spoils.SpoilsRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;

import java.util.List;

public abstract class SealedItem extends Item {

    protected SealedItem(Properties properties) {
        super(properties);
    }

    public abstract ResourceLocation unsealingTarget(ItemStack stack);

    public abstract int color(ItemStack stack);

    public abstract List<ItemStack> closedVariants();

    public ItemStack closed(String kind) {
        ItemStack stack = new ItemStack(this);
        stack.set(SpoilsRegistry.SEALED_CHOICE, new SealedChoice(kind, List.of()));
        return stack;
    }

    public abstract List<ItemStack> rollOptions(ItemStack stack, String kind, LootContext context);

    public static Component optionName(ItemStack option) {
        return option.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet().stream().findFirst()
                .map(entry -> Enchantment.getFullname(entry.getKey(), entry.getIntValue()))
                .orElseGet(option::getHoverName);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.has(SpoilsRegistry.SEALED_CHOICE)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer serverPlayer) Unsealing.open(serverPlayer, hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public Component getName(ItemStack stack) {
        SealedChoice choice = stack.get(SpoilsRegistry.SEALED_CHOICE);
        return choice == null
                ? super.getName(stack)
                : Component.translatable(getDescriptionId() + "." + choice.kind()).withColor(color(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SealedChoice choice = stack.get(SpoilsRegistry.SEALED_CHOICE);
        if (choice == null) return;
        String key = getDescriptionId();
        tooltip.add(Component.translatable(key + ".tooltip").withStyle(ChatFormatting.GRAY));
        if (!choice.items().isEmpty()) {
            choice.items().forEach(option -> tooltip.add(Component.literal("- ").withStyle(ChatFormatting.GRAY).append(optionName(option))));
            tooltip.add(Component.translatable(key + ".paid").withStyle(ChatFormatting.GREEN));
        } else if (context.level() != null) {
            UnsealingRecipe.find(context.level().getRecipeManager(), unsealingTarget(stack))
                    .map(recipe -> recipe.isFree() ? Component.translatable(key + ".free") : Component.translatable(key + ".cost", recipe.describeCost()))
                    .ifPresent(cost -> tooltip.add(cost.withStyle(ChatFormatting.GRAY)));
        }
    }
}
