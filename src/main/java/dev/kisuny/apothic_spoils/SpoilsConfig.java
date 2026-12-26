package dev.kisuny.apothic_spoils;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SpoilsConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue SEAL_LOOT = BUILDER
            .comment("Replace affixed gear found in loot with sealed bags. Only rarities that have an unsealing recipe are replaced.")
            .define("seal_loot_gear", true);
    public static final ModConfigSpec.BooleanValue SEAL_BOSS_DROPS = BUILDER
            .comment("Replace the guaranteed item of an Apotheosis invader with a sealed bag.")
            .define("seal_boss_gear", true);
    public static final ModConfigSpec.BooleanValue FADE_BOOKS = BUILDER
            .comment("Replace enchanted books found in loot with faded scrolls.")
            .define("fade_enchanted_books", true);
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ENCHANTMENT_BLACKLIST = BUILDER
            .comment("Enchantments that a faded scroll never offers. Ids (minecraft:mending) or tags (#minecraft:treasure).")
            .defineListAllowEmpty("enchantment_blacklist", List.of(), () -> "minecraft:mending", SpoilsConfig::isIdOrTag);

    private static final Map<String, ModConfigSpec.BooleanValue> ARMOR_COMPAT = new HashMap<>();

    static {
        BUILDER.comment("Armor from these mods can be worn by Apotheosis invaders and found with affixes. Does nothing if the mod is missing. Use /reload after a change.").push("armor_compat");
        armorCompat("copper", "Copper armor from backports of newer Minecraft versions.");
        armorCompat("hexerei", "Witch armor from Hexerei.");
        armorCompat("mowziesmobs", "Umvuthana masks from Mowzie's Mobs.");
        armorCompat("mythsandlegends", "Soulpiercer, Winter Stalker and Ironshade armor from Myths and Legends.");
        armorCompat("thaumaturge", "Thaumium armor from Thaumaturge.");
        BUILDER.pop();
    }

    static final ModConfigSpec SPEC = BUILDER.build();

    private static void armorCompat(String name, String comment) {
        ARMOR_COMPAT.put(name, BUILDER.comment(comment).define(name, true));
    }

    public static boolean isArmorCompatEnabled(String name) {
        return !ARMOR_COMPAT.containsKey(name) || ARMOR_COMPAT.get(name).get();
    }

    private static boolean isIdOrTag(Object value) {
        return value instanceof String id && ResourceLocation.tryParse(id.startsWith("#") ? id.substring(1) : id) != null;
    }

    public static boolean isBlacklisted(Holder<Enchantment> enchantment) {
        return ENCHANTMENT_BLACKLIST.get().stream().anyMatch(entry -> entry.startsWith("#")
                ? enchantment.is(TagKey.create(Registries.ENCHANTMENT, ResourceLocation.parse(entry.substring(1))))
                : enchantment.is(ResourceLocation.parse(entry)));
    }
}
