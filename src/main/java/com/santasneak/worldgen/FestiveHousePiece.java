package com.santasneak.worldgen;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;

public class FestiveHousePiece extends StructurePiece {
    private final BlockPos origin;

    public FestiveHousePiece(BlockPos origin) {
        super(ModWorldgen.FESTIVE_HOUSE_PIECE, 0, new BlockBox(
                origin.getX() - 1, origin.getY() - 3, origin.getZ() - 3,
                origin.getX() + FestiveHouseBuilder.SIZE_X + 1,
                origin.getY() + FestiveHouseBuilder.HEIGHT + 2,
                origin.getZ() + FestiveHouseBuilder.SIZE_Z + 1
        ));
        this.origin = origin;
    }

    public FestiveHousePiece(StructureContext context, NbtCompound nbt) {
        super(ModWorldgen.FESTIVE_HOUSE_PIECE, nbt);
        this.origin = new BlockPos(nbt.getInt("OX"), nbt.getInt("OY"), nbt.getInt("OZ"));
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("OX", origin.getX());
        nbt.putInt("OY", origin.getY());
        nbt.putInt("OZ", origin.getZ());
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator,
                         Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        FestiveHouseBuilder.build(world, origin, random, true, chunkBox);
    }
}
