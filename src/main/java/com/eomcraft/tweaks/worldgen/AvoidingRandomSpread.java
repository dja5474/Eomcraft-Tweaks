package com.eomcraft.tweaks.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.FrequencyReductionMethod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class AvoidingRandomSpread extends RandomSpreadStructurePlacement {
    public static final Codec<AvoidingRandomSpread> CODEC = RecordCodecBuilder.<AvoidingRandomSpread>mapCodec(
            i -> i.group(
                    Codec.intRange(0, 4096).fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing),
                    Codec.intRange(0, 4096).fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(p -> p.salt()),
                    RegistryCodecs.homogeneousList(Registries.STRUCTURE_SET).fieldOf("avoid").forGetter(p -> p.avoid),
                    Codec.intRange(1, 16).optionalFieldOf("avoid_chunks", 4).forGetter(p -> p.avoidChunks)
                )
                .apply(i, AvoidingRandomSpread::new)
        )
        .flatXmap(AvoidingRandomSpread::validate, AvoidingRandomSpread::validate)
        .codec();
    public static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, "eomcraft_tweaks");
    public static final RegistryObject<StructurePlacementType<AvoidingRandomSpread>> TYPE = PLACEMENTS.register("avoiding_random_spread", () -> () -> CODEC);
    private static final ThreadLocal<Boolean> CHECKING = ThreadLocal.withInitial(() -> false);
    private final HolderSet<StructureSet> avoid;
    private final int avoidChunks;

    public AvoidingRandomSpread(int spacing, int separation, int salt, HolderSet<StructureSet> avoid, int avoidChunks) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, salt, Optional.empty(), spacing, separation, RandomSpreadType.LINEAR);
        this.avoid = avoid;
        this.avoidChunks = avoidChunks;
    }

    private static DataResult<AvoidingRandomSpread> validate(AvoidingRandomSpread p) {
        return p.spacing() <= p.separation() ? DataResult.error(() -> "spacing has to be larger than separation") : DataResult.success(p);
    }

    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        if (!super.isPlacementChunk(state, x, z)) {
            return false;
        }

        if (CHECKING.get()) {
            return true;
        }

        CHECKING.set(true);

        try {
            for (Holder<StructureSet> other : this.avoid) {
                if (state.hasStructureChunkInRange(other, x, z, this.avoidChunks)) {
                    return false;
                }
            }

            return true;
        } finally {
            CHECKING.set(false);
        }
    }

    public StructurePlacementType<?> type() {
        return (StructurePlacementType<?>)TYPE.get();
    }
}
