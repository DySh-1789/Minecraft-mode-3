package com.santasneak.item;

import com.santasneak.config.ModConfig;
import com.santasneak.game.ShiftManager;
import com.santasneak.registry.ModBlocks;
import com.santasneak.registry.ModSounds;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SantaSackItem extends Item {
    public static final String GIFTS_KEY = "Gifts";
    public static final int DEFAULT_GIFTS = 12;

    public SantaSackItem(Settings settings) {
        super(settings);
    }

    public static int getGifts(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null || !nbt.contains(GIFTS_KEY)) {
            return DEFAULT_GIFTS;
        }
        return nbt.getInt(GIFTS_KEY);
    }

    public static void setGifts(ItemStack stack, int count) {
        stack.getOrCreateNbt().putInt(GIFTS_KEY, Math.max(0, count));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        ItemStack stack = context.getStack();
        if (player == null) {
            return ActionResult.PASS;
        }

        BlockPos placePos = context.getBlockPos().offset(context.getSide());
        if (!world.getBlockState(placePos).isReplaceable()) {
            return ActionResult.FAIL;
        }

        int gifts = getGifts(stack);
        if (gifts <= 0) {
            if (!world.isClient) {
                player.sendMessage(Text.literal(ModConfig.get().isRussian()
                        ? "§c[Мешок] Подарки закончились! Используйте /santa start для новой смены."
                        : "§c[Sack] Out of gifts! Run /santa start for a new shift."), true);
            }
            return ActionResult.FAIL;
        }

        if (!world.isClient && world instanceof ServerWorld serverWorld && player instanceof ServerPlayerEntity serverPlayer) {
            Block[] boxes = new Block[]{ModBlocks.GIFT_BOX_RED, ModBlocks.GIFT_BOX_GREEN, ModBlocks.GIFT_BOX_GOLD};
            Block chosen = boxes[world.random.nextInt(boxes.length)];
            BlockState placedState = chosen.getDefaultState();
            world.setBlockState(placePos, placedState);
            world.playSound(null, placePos, ModSounds.GIFT_PLACED, SoundCategory.BLOCKS, 0.8f, 1.0f + (world.random.nextFloat() - 0.5f) * 0.2f);
            if (!player.isCreative()) {
                setGifts(stack, gifts - 1);
            }
            ShiftManager.onGiftPlaced(serverWorld, serverPlayer, placePos);
        }

        return ActionResult.success(world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        int gifts = getGifts(stack);
        boolean ru = ModConfig.get().isRussian();
        tooltip.add(Text.literal((ru ? "Подарков в мешке: " : "Gifts remaining: ") + gifts).formatted(Formatting.GOLD));
        tooltip.add(Text.literal(ru ? "ПКМ по полу рядом с ёлкой — положить подарок" : "Right-click near a tree to place a gift").formatted(Formatting.GRAY));
    }
}
