package dev.kisuny.apothic_spoils.compat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.kisuny.apothic_spoils.SpoilsConfig;
import net.neoforged.neoforge.common.conditions.ICondition;

public record ArmorCompatCondition(String name) implements ICondition {
    public static final MapCodec<ArmorCompatCondition> CODEC = Codec.STRING.fieldOf("name").xmap(ArmorCompatCondition::new, ArmorCompatCondition::name);

    @Override
    public boolean test(IContext context) {
        return SpoilsConfig.isArmorCompatEnabled(name);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
