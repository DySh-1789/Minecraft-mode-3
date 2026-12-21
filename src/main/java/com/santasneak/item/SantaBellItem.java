package com.santasneak.item;

import com.santasneak.config.ModConfig;
import com.santasneak.game.NoiseManager;
import com.santasneak.game.ShiftManager;
import com.santasneak.registry.ModSounds;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SantaBellItem extends Item {
    public SantaBellItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient && world instanceof ServerWorld serverWorld && user instanceof ServerPlayerEntity serverPlayer) {
            world.playSound(null, user.getBlockPos(), ModSounds.SLEIGH_BELL, SoundCategory.PLAYERS, 1.0f, 1.0f);
            if (user.isSneaking()) {
                if (ShiftManager.hasActiveShift(serverPlayer)) {
                    ShiftManager.endShift(serverPlayer, false);
                } else {
                    ShiftManager.startShift(serverPlayer);
                }
            } else {
                // Loud festive chime alerts nearby sleeping villagers!
                NoiseManager.emitNoise(serverWorld, serverPlayer, user.getPos(), 14.0, 0.45f, "bell");
                serverPlayer.sendMessage(Text.literal(ModConfig.get().isRussian()
                        ? "§e♪ Дзинь-дзинь! §7(Осторожно: шум может разбудить жителей!)"
                        : "§e♪ Jingle-jingle! §7(Careful: loud noise wakes residents!)"), true);
            }
            user.getItemCooldownManager().set(this, 25);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        boolean ru = ModConfig.get().isRussian();
        tooltip.add(Text.literal(ru ? "Shift + ПКМ — начать / завершить смену Санты" : "Shift + Right-click — start / end Santa shift").formatted(Formatting.GOLD));
        tooltip.add(Text.literal(ru ? "ПКМ — позвонить (привлекает жителей)" : "Right-click — ring bell (creates noise)").formatted(Formatting.GRAY));
    }
}
