package com.santasneak.worldgen;

import com.santasneak.SantaSneakMod;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.structure.StructureType;

public final class ModWorldgen {
    public static final StructurePieceType FESTIVE_HOUSE_PIECE = Registry.register(
            Registries.STRUCTURE_PIECE,
            new Identifier(SantaSneakMod.MOD_ID, "festive_house_piece"),
            FestiveHousePiece::new
    );

    public static final StructureType<FestiveHouseStructure> FESTIVE_HOUSE_TYPE = Registry.register(
            Registries.STRUCTURE_TYPE,
            new Identifier(SantaSneakMod.MOD_ID, "festive_house"),
            () -> FestiveHouseStructure.CODEC
    );

    public static void init() {
        // Static initialization triggers registration
    }

    private ModWorldgen() {}
}
