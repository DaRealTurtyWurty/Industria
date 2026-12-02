package dev.turtywurty.industria.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.turtywurty.industria.Industria;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;

import java.util.List;

public record ConstructionBlueprint(int formatVersion, List<BlueprintPartDefinition> assemblies) {
    public static final int FORMAT_VERSION = 2;
    public static final ConstructionBlueprint EMPTY = new ConstructionBlueprint(FORMAT_VERSION, List.of());

    public static final Codec<ConstructionBlueprint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("format_version").forGetter(ConstructionBlueprint::formatVersion),
        ExtraCodecs.listOf(BlueprintPartDefinition.CODEC).fieldOf("assemblies")
            .forGetter(ConstructionBlueprint::assemblies))
        .apply(instance, ConstructionBlueprint::new));

    public static final ResourceKey<Registry<ConstructionBlueprint>> REGISTRY_KEY = ResourceKey
        .createRegistryKey(Industria.id("construction_blueprints"));

    public static List<Identifier> availableIds(MinecraftServer server) {
        return server.reloadableRegistries().lookup().lookupOrThrow(REGISTRY_KEY).listElements()
            .filter(entry -> !entry.value().assemblies().isEmpty())
            .map(entry -> entry.key().identifier())
            .sorted()
            .toList();
    }
}
