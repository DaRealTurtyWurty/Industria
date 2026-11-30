package dev.turtywurty.industria.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public record BlueprintPartDefinition(
    String id,
    List<String> parts,
    List<IndustriaIngredient> ingredients,
    List<OrientedBox> boxes
) {
    public static final Codec<BlueprintPartDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(BlueprintPartDefinition::id),
        Codec.STRING.listOf().fieldOf("parts").forGetter(BlueprintPartDefinition::parts),
        IndustriaIngredient.CODEC.listOf().fieldOf("ingredients").forGetter(BlueprintPartDefinition::ingredients),
        OrientedBox.CODEC.listOf().fieldOf("boxes").forGetter(BlueprintPartDefinition::boxes))
        .apply(instance, BlueprintPartDefinition::new));
}
