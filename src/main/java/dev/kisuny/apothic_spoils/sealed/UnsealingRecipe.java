package dev.kisuny.apothic_spoils.sealed;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.shadowsoffire.placebo.util.EnchantmentUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record UnsealingRecipe(ResourceLocation target, Optional<SizedIngredient> cost, int experience) implements Recipe<RecipeInput> {
    private static final MapCodec<UnsealingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("target").forGetter(UnsealingRecipe::target),
            SizedIngredient.NESTED_CODEC.optionalFieldOf("cost").forGetter(UnsealingRecipe::cost),
            Codec.INT.optionalFieldOf("experience", 0).forGetter(UnsealingRecipe::experience)
    ).apply(instance, UnsealingRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, UnsealingRecipe> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, UnsealingRecipe::target,
            ByteBufCodecs.optional(SizedIngredient.STREAM_CODEC), UnsealingRecipe::cost,
            ByteBufCodecs.VAR_INT, UnsealingRecipe::experience,
            UnsealingRecipe::new
    );

    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ApothicSpoils.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ApothicSpoils.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<UnsealingRecipe>> TYPE =
            TYPES.register("unsealing", () -> RecipeType.simple(ApothicSpoils.locate("unsealing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<UnsealingRecipe>> SERIALIZER =
            SERIALIZERS.register("unsealing", () -> new RecipeSerializer<UnsealingRecipe>() {
                @Override
                public MapCodec<UnsealingRecipe> codec() {
                    return CODEC;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, UnsealingRecipe> streamCodec() {
                    return STREAM_CODEC;
                }
            });

    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        SERIALIZERS.register(modEventBus);
    }

    public static Optional<UnsealingRecipe> find(RecipeManager recipes, ResourceLocation target) {
        return recipes.getAllRecipesFor(TYPE.get()).stream().map(RecipeHolder::value)
                .filter(recipe -> recipe.target.equals(target)).findFirst();
    }

    public boolean isFree() {
        return cost.isEmpty() && experience == 0;
    }

    public Component describeCost() {
        List<Component> parts = new ArrayList<>();
        cost.ifPresent(items -> parts.add(Component.literal(items.count() + " x ").append(items.getItems().length == 0 ? Component.literal("?") : items.getItems()[0].getHoverName())));
        if (experience > 0) parts.add(Component.translatable("apothic_spoils.experience", experience));
        return ComponentUtils.formatList(parts, Component.literal(" + "));
    }

    public boolean pay(Player player) {
        if (player.hasInfiniteMaterials()) return true;
        if (cost.isPresent() && ContainerHelper.clearOrCountMatchingItems(player.getInventory(), cost.get().ingredient(), cost.get().count(), true) < cost.get().count()) return false;
        if (experience > 0 && !EnchantmentUtils.chargeExperience(player, experience)) return false;
        cost.ifPresent(items -> ContainerHelper.clearOrCountMatchingItems(player.getInventory(), items.ingredient(), items.count(), false));
        return true;
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return TYPE.get();
    }
}
