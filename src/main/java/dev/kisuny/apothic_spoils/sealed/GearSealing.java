package dev.kisuny.apothic_spoils.sealed;

import dev.kisuny.apothic_spoils.ApothicSpoils;
import dev.kisuny.apothic_spoils.SpoilsConfig;
import dev.kisuny.apothic_spoils.SpoilsRegistry;
import dev.kisuny.apothic_spoils.compat.AStagesCompat;
import dev.shadowsoffire.apotheosis.Apoth;
import dev.shadowsoffire.apotheosis.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.affix.ItemAffixes;
import dev.shadowsoffire.apotheosis.loot.AffixLootEntry;
import dev.shadowsoffire.apotheosis.loot.AffixLootRegistry;
import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.mobs.types.Invader;
import dev.shadowsoffire.apotheosis.tiers.Constraints;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class GearSealing {
    private static final Map<LootCategory, GearGroup> GROUPS = Map.of(
            Apoth.LootCategories.MELEE_WEAPON, GearGroup.WEAPON,
            Apoth.LootCategories.TRIDENT, GearGroup.WEAPON,
            Apoth.LootCategories.BOW, GearGroup.WEAPON,
            Apoth.LootCategories.HELMET, GearGroup.ARMOR,
            Apoth.LootCategories.CHESTPLATE, GearGroup.ARMOR,
            Apoth.LootCategories.LEGGINGS, GearGroup.ARMOR,
            Apoth.LootCategories.BOOTS, GearGroup.ARMOR,
            Apoth.LootCategories.SHIELD, GearGroup.ARMOR,
            Apoth.LootCategories.BREAKER, GearGroup.TOOL,
            Apoth.LootCategories.SHEARS, GearGroup.TOOL
    );

    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity boss = event.getEntity();
        if (!SpoilsConfig.SEAL_BOSS_DROPS.get() || !boss.getPersistentData().contains(Invader.BOSS_KEY)) return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (hasAffixes(stack) && AffixHelper.getName(stack).getString().contains(boss.getName().getString())) drop.setItem(seal(stack, boss.level()));
        }
    }

    public static void onBagFound(AdvancementEvent.AdvancementProgressEvent event) {
        if (event.getProgressType() != AdvancementEvent.AdvancementProgressEvent.ProgressType.GRANT || !event.getAdvancement().id().equals(ApothicSpoils.locate("sealed_gear"))) return;
        ServerPlayer player = (ServerPlayer) event.getEntity();
        AdvancementHolder haven = player.server.getAdvancements().get(WorldTier.HAVEN.getUnlockAdvancement());
        if (haven != null) haven.value().criteria().keySet().forEach(criterion -> player.getAdvancements().award(haven, criterion));
    }

    public static void sealLoot(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (SpoilsConfig.SEAL_LOOT.get()) loot.replaceAll(stack -> hasAffixes(stack) ? seal(stack, context.getLevel()) : stack);
    }

    private static boolean hasAffixes(ItemStack stack) {
        return stack.has(Apoth.Components.RARITY) && !stack.getOrDefault(Apoth.Components.AFFIXES, ItemAffixes.EMPTY).isEmpty();
    }

    private static ItemStack seal(ItemStack found, Level level) {
        DynamicHolder<LootRarity> rarity = AffixHelper.getRarity(found);
        GearGroup group = GROUPS.get(LootCategory.forItem(found));
        if (group == null || !rarity.isBound() || UnsealingRecipe.find(level.getRecipeManager(), rarity.getId()).isEmpty()) return found;

        ItemStack sealed = SpoilsRegistry.SEALED_GEAR.get().closed(group.id());
        AffixHelper.setRarity(sealed, rarity.get());
        return sealed;
    }

    public static List<ItemStack> rollOptions(String kind, LootRarity rarity, LootContext context) {
        GenContext genContext = GenContext.forLoot(context);
        List<ItemStack> options = new ArrayList<>();
        Set<Item> used = new HashSet<>();
        Set<Item> restricted = new HashSet<>();
        Predicate<AffixLootEntry> suitable = entry -> GROUPS.containsKey(entry.getType()) && GROUPS.get(entry.getType()).id().equals(kind)
                && (entry.rarities().isEmpty() || entry.rarities().contains(rarity))
                && !restricted.contains(entry.stack().getItem());

        while (options.size() < SealedChoice.OPTION_COUNT) {
            AffixLootEntry entry = pick(genContext, suitable.and(candidate -> !used.contains(candidate.stack().getItem())));
            if (entry == null) entry = pick(genContext, suitable);
            if (entry == null) break;
            ItemStack option = LootController.createLootItem(entry.stack(), entry.getType(), rarity, genContext);
            if (ModList.get().isLoaded("astages") && AStagesCompat.isRestricted(option, context)) restricted.add(entry.stack().getItem());
            else {
                used.add(option.getItem());
                options.add(option);
            }
        }
        return options;
    }

    @Nullable
    private static AffixLootEntry pick(GenContext context, Predicate<AffixLootEntry> filter) {
        return AffixLootRegistry.INSTANCE.getRandomItem(context, Constraints.eval(context), filter);
    }
}
