package com.santasneak.client.hud;

import com.santasneak.client.ClientHudState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class StealthHudOverlay {
    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) {
            return;
        }
        if (!ClientHudState.shiftActive && ClientHudState.suspicion <= 0.02f && !ClientHudState.interrogationOpen) {
            return;
        }

        TextRenderer tr = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth();

        int panelW = 210;
        int panelH = 30;
        int x = (sw - panelW) / 2;
        int y = 8;

        // Festive dark pine panel with gold rim
        ctx.fill(x - 1, y - 1, x + panelW + 1, y + panelH + 1, 0xCCFFD166);
        ctx.fill(x, y, x + panelW, y + panelH, 0xCC122620);

        // Top line: Gift counter, score, voice indicator
        String voiceBadge = ClientHudState.voiceConnected ? "§b🎙" : "§7💬";
        String header = "§6🎁 " + ClientHudState.giftsDelivered + "/" + ClientHudState.giftsTotal
                + "   §e★ " + ClientHudState.score
                + "   " + voiceBadge;
        ctx.drawTextWithShadow(tr, header, x + 8, y + 4, 0xFFFFFF);

        // Right-aligned stealth state label
        float s = Math.max(0.0f, Math.min(1.0f, ClientHudState.suspicion));
        String status;
        int barColor;
        if (ClientHudState.interrogationOpen || s >= 0.99f) {
            status = "§c§l!";
            barColor = 0xFFE63946;
        } else if (s >= 0.40f) {
            status = "§e?";
            barColor = 0xFFFFB703;
        } else {
            status = "§a●";
            barColor = 0xFF52B788;
        }
        ctx.drawTextWithShadow(tr, status, x + panelW - 14, y + 4, 0xFFFFFF);

        // Suspicion bar
        int barX = x + 8;
        int barY = y + 17;
        int barW = 118;
        ctx.fill(barX, barY, barX + barW, barY + 6, 0xAA000000);
        int fillW = (int) (barW * s);
        if (fillW > 0) {
            ctx.fill(barX, barY, barX + fillW, barY + 6, barColor);
        }

        // Noise bar
        int nX = barX + barW + 8;
        int nW = 68;
        float n = Math.max(0.0f, Math.min(1.0f, ClientHudState.noiseLevel));
        ctx.fill(nX, barY, nX + nW, barY + 6, 0xAA000000);
        int nFill = (int) (nW * n);
        if (nFill > 0) {
            int nCol = n > 0.6f ? 0xFFF77F00 : 0xFF8ECAE6;
            ctx.fill(nX, barY, nX + nFill, barY + 6, nCol);
        }
    }

    private StealthHudOverlay() {}
}
