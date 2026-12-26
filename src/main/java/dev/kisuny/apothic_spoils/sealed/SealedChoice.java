package dev.kisuny.apothic_spoils.sealed;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;

public record SealedChoice(String kind, ItemContainerContents options) {
    public static final int OPTION_COUNT = 3;
    public static final List<String> KINDS = List.of("any", "weapon", "armor", "tool");

    public static final Codec<SealedChoice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("kind").forGetter(SealedChoice::kind),
            ItemContainerContents.CODEC.optionalFieldOf("options", ItemContainerContents.EMPTY).forGetter(SealedChoice::options)
    ).apply(instance, SealedChoice::new));

    public SealedChoice(String kind, List<ItemStack> options) {
        this(kind, ItemContainerContents.fromItems(options));
    }

    public List<ItemStack> items() {
        return options.stream().toList();
    }
}
