package com.santasneak.registry;

import com.santasneak.SantaSneakMod;
import com.santasneak.block.ChimneyBlock;
import com.santasneak.block.ChristmasTreeBlock;
import com.santasneak.block.GiftBoxBlock;
import com.santasneak.block.MilkAndCookiesBlock;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public final class ModBlocks {
    public static final Block GIFT_BOX_RED = register("gift_box_red",
            new GiftBoxBlock(FabricBlockSettings.copyOf(Blocks.RED_WOOL).strength(0.5f).sounds(BlockSoundGroup.WOOL).nonOpaque(), "red"));
    public static final Block GIFT_BOX_GREEN = register("gift_box_green",
            new GiftBoxBlock(FabricBlockSettings.copyOf(Blocks.GREEN_WOOL).strength(0.5f).sounds(BlockSoundGroup.WOOL).nonOpaque(), "green"));
    public static final Block GIFT_BOX_GOLD = register("gift_box_gold",
            new GiftBoxBlock(FabricBlockSettings.copyOf(Blocks.YELLOW_WOOL).strength(0.5f).sounds(BlockSoundGroup.WOOL).nonOpaque(), "gold"));

    public static final Block CHRISTMAS_TREE = register("christmas_tree",
            new ChristmasTreeBlock(FabricBlockSettings.copyOf(Blocks.SPRUCE_LEAVES)
                    .mapColor(MapColor.DARK_GREEN)
                    .strength(0.7f)
                    .luminance(state -> 12)
                    .sounds(BlockSoundGroup.GRASS)
                    .nonOpaque()));

    public static final Block CHIMNEY = register("chimney",
            new ChimneyBlock(FabricBlockSettings.copyOf(Blocks.BRICKS)
                    .strength(1.6f)
                    .sounds(BlockSoundGroup.STONE)
                    .nonOpaque()));

    public static final Block MILK_AND_COOKIES = register("milk_and_cookies",
            new MilkAndCookiesBlock(FabricBlockSettings.copyOf(Blocks.CAKE)
                    .strength(0.3f)
                    .sounds(BlockSoundGroup.WOOD)
                    .nonOpaque()));

    private static Block register(String name, Block block) {
        Identifier id = new Identifier(SantaSneakMod.MOD_ID, name);
        Block registered = Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(registered, new Item.Settings()));
        return registered;
    }

    public static boolean isGiftBox(Block block) {
        return block instanceof GiftBoxBlock;
    }

    public static void init() {
        // Static initialization triggers registration
    }

    private ModBlocks() {}
}
