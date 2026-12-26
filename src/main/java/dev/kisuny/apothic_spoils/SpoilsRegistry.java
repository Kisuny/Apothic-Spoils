package dev.kisuny.apothic_spoils;

import com.mojang.serialization.MapCodec;
import dev.kisuny.apothic_spoils.compat.ArmorCompatCondition;
import dev.kisuny.apothic_spoils.sealed.FadedScrollItem;
import dev.kisuny.apothic_spoils.sealed.SealedChoice;
import dev.kisuny.apothic_spoils.sealed.SealedGearItem;
import dev.kisuny.apothic_spoils.sealed.UnsealingRecipe;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class SpoilsRegistry {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ApothicSpoils.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ApothicSpoils.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS = DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, ApothicSpoils.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ApothicSpoils.MOD_ID);

    public static final DeferredItem<SealedGearItem> SEALED_GEAR = ITEMS.register("sealed_gear", () -> new SealedGearItem(new Item.Properties()));
    public static final DeferredItem<FadedScrollItem> FADED_SCROLL = ITEMS.register("faded_scroll", () -> new FadedScrollItem(new Item.Properties()));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SealedChoice>> SEALED_CHOICE =
            COMPONENTS.registerComponentType("sealed_choice", builder -> builder.persistent(SealedChoice.CODEC));

    static {
        CONDITIONS.register("armor_compat", () -> ArmorCompatCondition.CODEC);
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.apothic_spoils"))
                .icon(SEALED_GEAR::toStack)
                .displayItems((parameters, output) -> {
                    output.acceptAll(SEALED_GEAR.get().closedVariants());
                    output.acceptAll(FADED_SCROLL.get().closedVariants());
                })
                .build());
    }

    static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        COMPONENTS.register(modEventBus);
        CONDITIONS.register(modEventBus);
        TABS.register(modEventBus);
        UnsealingRecipe.register(modEventBus);
    }
}
