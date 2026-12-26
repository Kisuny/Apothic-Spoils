package dev.kisuny.apothic_spoils.sealed;

import dev.kisuny.apothic_spoils.SpoilsRegistry;
import dev.kisuny.apothic_spoils.network.SealedOpenedPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

public final class Unsealing {
    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack.getItem())) return;
        if (stack.get(SpoilsRegistry.SEALED_CHOICE).items().isEmpty()) stack = pay(player, hand, stack);
        if (stack.isEmpty()) return;
        int slot = ItemStack.matches(stack, player.getOffhandItem()) ? Inventory.SLOT_OFFHAND : player.getInventory().findSlotMatchingItem(stack);
        player.containerMenu.broadcastChanges();
        PacketDistributor.sendToPlayer(player, new SealedOpenedPayload(slot));
    }

    private static ItemStack pay(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        SealedItem item = (SealedItem) stack.getItem();
        String kind = stack.get(SpoilsRegistry.SEALED_CHOICE).kind();
        List<ItemStack> options = item.rollOptions(stack, kind, lootContext(player));
        if (options.size() < SealedChoice.OPTION_COUNT) {
            refuse(player, Component.translatable("apothic_spoils.not_ready"));
            return ItemStack.EMPTY;
        }
        if ((stack.getCount() > 1 || player.hasInfiniteMaterials()) && player.getInventory().getFreeSlot() < 0) {
            refuse(player, Component.translatable("apothic_spoils.no_space"));
            return ItemStack.EMPTY;
        }
        Optional<UnsealingRecipe> recipe = UnsealingRecipe.find(player.server.getRecipeManager(), item.unsealingTarget(stack));
        if (recipe.isPresent() && !recipe.get().pay(player)) {
            refuse(player, Component.translatable("apothic_spoils.cannot_pay", recipe.get().describeCost()));
            return ItemStack.EMPTY;
        }
        ItemStack opened = stack.copyWithCount(1);
        opened.set(SpoilsRegistry.SEALED_CHOICE, new SealedChoice(kind, options));
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, opened.copy(), false));
        player.getCooldowns().addCooldown(item, 10);
        player.level().playSound(null, player, SoundEvents.VAULT_INSERT_ITEM, SoundSource.PLAYERS, 0.8F, 1F);
        return opened;
    }

    private static void refuse(ServerPlayer player, Component reason) {
        player.displayClientMessage(reason, true);
        player.playNotifySound(SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.PLAYERS, 0.8F, 1F);
    }

    public static void choose(ServerPlayer player, int slot, int option) {
        Inventory inventory = player.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize()) return;
        SealedChoice choice = inventory.getItem(slot).get(SpoilsRegistry.SEALED_CHOICE);
        if (choice == null || option < 0 || option >= choice.items().size()) return;
        inventory.setItem(slot, choice.items().get(option));
        Vec3 hands = player.getEyePosition().add(player.getLookAngle().scale(0.7)).subtract(0, 0.4, 0);
        player.serverLevel().playSound(player, player, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.PLAYERS, 1F, 1F);
        player.serverLevel().getChunkSource().broadcast(player, new ClientboundLevelParticlesPacket(ParticleTypes.FIREWORK, false, hands.x, hands.y, hands.z, 0.05F, 0.05F, 0.05F, 0.1F, 16));
    }

    private static LootContext lootContext(ServerPlayer player) {
        return new LootContext.Builder(new LootParams.Builder(player.serverLevel())
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.CHEST)).create(Optional.empty());
    }
}
