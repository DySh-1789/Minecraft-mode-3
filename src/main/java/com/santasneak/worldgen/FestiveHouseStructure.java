package com.santasneak.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.Optional;

public class FestiveHouseStructure extends Structure {
    public static final Codec<FestiveHouseStructure> CODEC = createCodec(FestiveHouseStructure::new);

    public FestiveHouseStructure(Config config) {
        super(config);
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        int x = context.chunkPos().getStartX() + 3;
        int z = context.chunkPos().getStartZ() + 3;
        int y = context.chunkGenerator().getHeightInGround(
                x, z,
                Heightmap.Type.WORLD_SURFACE_WG,
                context.world(),
                context.noiseConfig()
        );
        // Avoid ocean/water bottoms
        if (y < context.chunkGenerator().getSeaLevel() + 1) {
            return Optional.empty();
        }
        BlockPos origin = new BlockPos(x, y, z);
        return Optional.of(new StructurePosition(origin, collector -> collector.addPiece(new FestiveHousePiece(origin))));
    }

    @Override
    public StructureType<?> getType() {
        return ModWorldgen.FESTIVE_HOUSE_TYPE;
    }
}
