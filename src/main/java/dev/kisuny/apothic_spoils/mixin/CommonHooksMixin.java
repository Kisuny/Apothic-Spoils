package dev.kisuny.apothic_spoils.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.kisuny.apothic_spoils.sealed.GearSealing;
import dev.kisuny.apothic_spoils.sealed.ScrollSealing;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CommonHooks.class, remap = false)
public abstract class CommonHooksMixin {
    @ModifyReturnValue(method = "modifyLoot(Lnet/minecraft/resources/ResourceLocation;Lit/unimi/dsi/fastutil/objects/ObjectArrayList;Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;", at = @At("RETURN"))
    private static ObjectArrayList<ItemStack> apothic_spoils$sealLoot(ObjectArrayList<ItemStack> loot, ResourceLocation table, ObjectArrayList<ItemStack> generated, LootContext context) {
        if (table != null && !table.getPath().startsWith("blocks/")) {
            ScrollSealing.sealLoot(loot, context);
            GearSealing.sealLoot(loot, context);
        }
        return loot;
    }
}
