package com.santasneak.registry;

import com.santasneak.SantaSneakMod;
import com.santasneak.item.DeliveryListItem;
import com.santasneak.item.SantaArmorMaterial;
import com.santasneak.item.SantaBellItem;
import com.santasneak.item.SantaSackItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class ModItems {
    public static final Item SANTA_HAT = register("santa_hat",
            new ArmorItem(SantaArmorMaterial.INSTANCE, ArmorItem.Type.HELMET, new FabricItemSettings()));
    public static final Item SANTA_COAT = register("santa_coat",
            new ArmorItem(SantaArmorMaterial.INSTANCE, ArmorItem.Type.CHESTPLATE, new FabricItemSettings()));
    public static final Item SANTA_PANTS = register("santa_pants",
            new ArmorItem(SantaArmorMaterial.INSTANCE, ArmorItem.Type.LEGGINGS, new FabricItemSettings()));
    public static final Item SANTA_BOOTS = register("santa_boots",
            new ArmorItem(SantaArmorMaterial.INSTANCE, ArmorItem.Type.BOOTS, new FabricItemSettings()));

    public static final Item SANTA_SACK = register("santa_sack",
            new SantaSackItem(new FabricItemSettings().maxCount(1)));
    public static final Item SANTA_BELL = register("santa_bell",
            new SantaBellItem(new FabricItemSettings().maxCount(1)));
    public static final Item DELIVERY_LIST = register("delivery_list",
            new DeliveryListItem(new FabricItemSettings().maxCount(1)));

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(SantaSneakMod.MOD_ID, name), item);
    }

    public static int countSantaArmorPieces(PlayerEntity player) {
        int count = 0;
        if (player.getEquippedStack(EquipmentSlot.HEAD).isOf(SANTA_HAT)) count++;
        if (player.getEquippedStack(EquipmentSlot.CHEST).isOf(SANTA_COAT)) count++;
        if (player.getEquippedStack(EquipmentSlot.LEGS).isOf(SANTA_PANTS)) count++;
        if (player.getEquippedStack(EquipmentSlot.FEET).isOf(SANTA_BOOTS)) count++;
        return count;
    }

    public static boolean isHoldingGift(PlayerEntity player) {
        ItemStack main = player.getMainHandStack();
        ItemStack off = player.getOffHandStack();
        return isGiftItem(main) || isGiftItem(off);
    }

    public static boolean isGiftItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.isOf(SANTA_SACK)) return SantaSackItem.getGifts(stack) > 0;
        return stack.isOf(ModBlocks.GIFT_BOX_RED.asItem())
                || stack.isOf(ModBlocks.GIFT_BOX_GREEN.asItem())
                || stack.isOf(ModBlocks.GIFT_BOX_GOLD.asItem());
    }

    public static void init() {
        // Static initialization triggers registration
    }

    private ModItems() {}
}
