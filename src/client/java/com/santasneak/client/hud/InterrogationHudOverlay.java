package com.santasneak.client.hud;

import com.santasneak.client.ClientHudState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.List;

public final class InterrogationHudOverlay {
    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) {
            return;
        }
        TextRenderer tr = mc.textRenderer;
        int sw = mc.getWindow().getScaledWidth();

        if (ClientHudState.interrogationOpen) {
            int cardW = Math.min(340, sw - 24);
            int x = (sw - cardW) / 2;
            int y = 44;

            List<OrderedText> wrappedQuestion = tr.wrapLines(Text.literal(ClientHudState.question), cardW - 20);
            int cardH = 66 + wrappedQuestion.size() * 10;

            // Festive crimson & gold border
            ctx.fill(x - 2, y - 2, x + cardW + 2, y + cardH + 2, 0xEEFFD166);
            ctx.fill(x, y, x + cardW, y + cardH, 0xE63D0C11);

            // Title row
            String title = (ClientHudState.followUp ? "§e⚠ " : "§c§l! ")
                    + ClientHudState.residentName
                    + " §7[" + ClientHudState.providerLabel + "]";
            ctx.drawTextWithShadow(tr, title, x + 10, y + 7, 0xFFFFFF);

            String timerStr = String.format("§e%.1fs", Math.max(0.0f, ClientHudState.remainingSeconds));
            ctx.drawTextWithShadow(tr, timerStr, x + cardW - tr.getWidth(timerStr) - 10, y + 7, 0xFFFFFF);

            // Question text
            int lineY = y + 20;
            for (OrderedText line : wrappedQuestion) {
                ctx.drawTextWithShadow(tr, line, x + 10, lineY, 0xFFF8F0);
                lineY += 10;
            }

            // Countdown bar
            int barY = lineY + 3;
            int barW = cardW - 20;
            float ratio = Math.max(0.0f, Math.min(1.0f,
                    ClientHudState.remainingSeconds / Math.max(1.0f, ClientHudState.maxDurationSeconds)));
            ctx.fill(x + 10, barY, x + 10 + barW, barY + 5, 0xAA000000);
            int col = ratio > 0.4f ? 0xFFFFD166 : 0xFFE63946;
            ctx.fill(x + 10, barY, x + 10 + (int) (barW * ratio), barY + 5, col);

            boolean ru = mc.getLanguageManager().getLanguage().toLowerCase().startsWith("ru");

            // Evidence badges
            String suitBadge = ClientHudState.santaPieces >= 2
                    ? (ru ? "§a✔ Костюм" : "§a✔ Suit")
                    : (ru ? "§c✖ Костюм" : "§c✖ Suit");
            String giftBadge = (ClientHudState.holdingGift || ClientHudState.giftPlaced)
                    ? (ru ? "§a✔ Подарок" : "§a✔ Gift")
                    : (ru ? "§c✖ Подарок" : "§c✖ Gift");
            String speakBadge = ClientHudState.speaking ? (ru ? "   §b§l🎙 ГОВОРИТЕ..." : "   §b§l🎙 SPEAKING...") : "";
            ctx.drawTextWithShadow(tr, suitBadge + "  " + giftBadge + speakBadge, x + 10, barY + 10, 0xFFFFFF);

            // Hint / live voice status
            String hint = !ClientHudState.statusLine.isEmpty() ? ClientHudState.statusLine : ClientHudState.voiceHint;
            ctx.drawTextWithShadow(tr, tr.trimToWidth("§7" + hint, cardW - 20), x + 10, barY + 23, 0xDDDDDD);
            return;
        }

        // Brief verdict toast after interrogation ends
        if (System.currentTimeMillis() < ClientHudState.resultExpireMs && !ClientHudState.resultVerdict.isEmpty()) {
            boolean ru = mc.getLanguageManager().getLanguage().toLowerCase().startsWith("ru");
            boolean believed = "BELIEVED".equalsIgnoreCase(ClientHudState.resultVerdict);
            int cardW = Math.min(310, sw - 24);
            int x = (sw - cardW) / 2;
            int y = 46;
            int border = believed ? 0xEE52B788 : 0xEEE63946;
            int bg = believed ? 0xE0112A1F : 0xE03A0E12;
            List<OrderedText> lines = tr.wrapLines(Text.literal(ClientHudState.resultReply), cardW - 20);
            int cardH = 26 + lines.size() * 10;
            ctx.fill(x - 1, y - 1, x + cardW + 1, y + cardH + 1, border);
            ctx.fill(x, y, x + cardW, y + cardH, bg);
            String hdr = (believed
                    ? (ru ? "§a§l✔ ПОВЕРИЛ " : "§a§l✔ BELIEVED ")
                    : (ru ? "§c§l✖ НЕ ПОВЕРИЛ " : "§c§l✖ REJECTED "))
                    + "§7(" + ClientHudState.resultScore + "%)";
            ctx.drawTextWithShadow(tr, hdr, x + 10, y + 6, 0xFFFFFF);
            int ly = y + 19;
            for (OrderedText l : lines) {
                ctx.drawTextWithShadow(tr, l, x + 10, ly, 0xFFFFFF);
                ly += 10;
            }
        }
    }

    private InterrogationHudOverlay() {}
}
