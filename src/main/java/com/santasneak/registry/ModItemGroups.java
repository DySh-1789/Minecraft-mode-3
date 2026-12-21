package com.santasneak.registry;

import com.santasneak.SantaSneakMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ModItemGroups {
    public static final ItemGroup SANTA_GROUP = Registry.register(
            Registries.ITEM_GROUP,
            new Identifier(SantaSneakMod.MOD_ID, "main"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.santasneak.main"))
                    .icon(() -> new ItemStack(ModItems.SANTA_SACK))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.SANTA_HAT);
                        entries.add(ModItems.SANTA_COAT);
                        entries.add(ModItems.SANTA_PANTS);
                        entries.add(ModItems.SANTA_BOOTS);
                        entries.add(ModItems.SANTA_SACK);
                        entries.add(ModItems.SANTA_BELL);
                        entries.add(ModItems.DELIVERY_LIST);
                        entries.add(ModBlocks.GIFT_BOX_RED);
                        entries.add(ModBlocks.GIFT_BOX_GREEN);
                        entries.add(ModBlocks.GIFT_BOX_GOLD);
                        entries.add(ModBlocks.CHRISTMAS_TREE);
                        entries.add(ModBlocks.CHIMNEY);
                        entries.add(ModBlocks.MILK_AND_COOKIES);
                    })
                    .build()
    );

    public static void init() {
        // Static initialization triggers registration
    }

    private ModItemGroups() {}
}
