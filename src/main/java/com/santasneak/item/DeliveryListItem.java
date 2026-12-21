package com.santasneak.item;

import com.santasneak.config.ModConfig;
import com.santasneak.game.ShiftManager;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class DeliveryListItem extends Item {
    public DeliveryListItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && user instanceof ServerPlayerEntity serverPlayer) {
            ShiftManager.sendStatusToChat(serverPlayer);
            user.getItemCooldownManager().set(this, 15);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        boolean ru = ModConfig.get().isRussian();
        tooltip.add(Text.literal(ru ? "ПКМ — показать список домов и координаты ёлок" : "Right-click — show target houses & tree coords").formatted(Formatting.AQUA));
    }
}
