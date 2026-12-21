package com.santasneak.client.gui;

import com.santasneak.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

/**
 * Festive startup & on-demand API configuration screen for Santa Sneak.
 * Stores Gemini / Grok / Whisper API keys strictly locally in config/santasneak.json
 * (never transmitted to multiplayer servers).
 */
public class ApiConfigScreen extends Screen {
    private final Screen parent;
    private final boolean launchedAtStartup;

    private ModConfig.ExcuseProviderMode excuseMode;
    private ModConfig.VoiceSttMode voiceSttMode;
    private boolean showOnLaunch;
    private boolean showOnLaunchTouched = false;
    private boolean revealKeys = false;

    private TextFieldWidget geminiKeyField;
    private TextFieldWidget geminiModelField;
    private TextFieldWidget grokKeyField;
    private TextFieldWidget grokModelField;
    private TextFieldWidget whisperKeyField;

    private ButtonWidget excuseModeBtn;
    private ButtonWidget voiceModeBtn;
    private ButtonWidget showOnLaunchBtn;
    private ButtonWidget revealBtn;

    private String statusMessage = "";
    private int statusColor = 0x52B788;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private boolean ru;

    public ApiConfigScreen(Screen parent, boolean launchedAtStartup) {
        super(Text.literal("Santa Sneak — API Setup"));
        this.parent = parent;
        this.launchedAtStartup = launchedAtStartup;

        ModConfig cfg = ModConfig.get();
        this.excuseMode = cfg.excuseMode;
        this.voiceSttMode = cfg.voiceSttMode;
        this.showOnLaunch = cfg.showApiSetupOnLaunch;
    }

    @Override
    protected void init() {
        this.ru = this.client != null
                && this.client.getLanguageManager().getLanguage().toLowerCase().startsWith("ru");

        panelW = Math.min(400, this.width - 20);
        panelH = 214;
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(8, (this.height - panelH) / 2);

        ModConfig cfg = ModConfig.get();

        int innerX = panelX + 12;
        int innerW = panelW - 24;
        int halfW = (innerW - 8) / 2;
        int keyW = (int) (innerW * 0.63) - 24;
        int eyeX = innerX + keyW + 2;
        int modelX = eyeX + 24;
        int modelW = (panelX + panelW - 12) - modelX;

        // Preserve existing typed values on window resize
        String prevGeminiKey = geminiKeyField != null ? geminiKeyField.getText() : cfg.geminiApiKey;
        String prevGeminiModel = geminiModelField != null ? geminiModelField.getText() : cfg.geminiModel;
        String prevGrokKey = grokKeyField != null ? grokKeyField.getText() : cfg.grokApiKey;
        String prevGrokModel = grokModelField != null ? grokModelField.getText() : cfg.grokModel;
        String prevWhisperKey = whisperKeyField != null ? whisperKeyField.getText() : cfg.whisperApiKey;

        // Mode cycle buttons row
        excuseModeBtn = ButtonWidget.builder(getExcuseModeLabel(), btn -> {
            ModConfig.ExcuseProviderMode[] values = ModConfig.ExcuseProviderMode.values();
            excuseMode = values[(excuseMode.ordinal() + 1) % values.length];
            btn.setMessage(getExcuseModeLabel());
        }).dimensions(innerX, panelY + 34, halfW, 18).build();
        this.addDrawableChild(excuseModeBtn);

        voiceModeBtn = ButtonWidget.builder(getVoiceModeLabel(), btn -> {
            ModConfig.VoiceSttMode[] values = ModConfig.VoiceSttMode.values();
            voiceSttMode = values[(voiceSttMode.ordinal() + 1) % values.length];
            btn.setMessage(getVoiceModeLabel());
        }).dimensions(innerX + halfW + 8, panelY + 34, halfW, 18).build();
        this.addDrawableChild(voiceModeBtn);

        // Row 1: Gemini API Key + Eye + Model
        geminiKeyField = createSecretField(innerX, panelY + 67, keyW, "Gemini API Key", prevGeminiKey);
        this.addDrawableChild(geminiKeyField);

        revealBtn = ButtonWidget.builder(Text.literal(revealKeys ? "🙈" : "👁"), btn -> {
            revealKeys = !revealKeys;
            btn.setMessage(Text.literal(revealKeys ? "🙈" : "👁"));
        }).dimensions(eyeX, panelY + 66, 20, 18).build();
        this.addDrawableChild(revealBtn);

        geminiModelField = createPlainField(modelX, panelY + 67, modelW, 64, "gemini-2.5-flash", prevGeminiModel);
        this.addDrawableChild(geminiModelField);

        // Row 2: Grok API Key + Model
        grokKeyField = createSecretField(innerX, panelY + 100, keyW + 22, "Grok API Key", prevGrokKey);
        this.addDrawableChild(grokKeyField);

        grokModelField = createPlainField(modelX, panelY + 100, modelW, 64, "grok-3-mini", prevGrokModel);
        this.addDrawableChild(grokModelField);

        // Row 3: Whisper API Key + Show-on-launch toggle
        whisperKeyField = createSecretField(innerX, panelY + 133, keyW + 22, "Whisper API Key", prevWhisperKey);
        this.addDrawableChild(whisperKeyField);

        showOnLaunchBtn = ButtonWidget.builder(getShowOnLaunchLabel(), btn -> {
            showOnLaunch = !showOnLaunch;
            btn.setMessage(getShowOnLaunchLabel());
        }).dimensions(modelX, panelY + 132, modelW, 18).build();
        this.addDrawableChild(showOnLaunchBtn);

        // Bottom action buttons
        int btnY = panelY + panelH - 28;
        int btnGap = 6;
        int btnW = (innerW - btnGap * 2) / 3;

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ru ? "§a✔ Сохранить" : "§a✔ Save"),
                btn -> saveAndClose(false)
        ).dimensions(innerX, btnY, btnW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ru ? "Локально (без API)" : "Local (No API)"),
                btn -> saveAndClose(true)
        ).dimensions(innerX + btnW + btnGap, btnY, btnW, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.literal(ru ? (launchedAtStartup ? "Позже" : "Отмена") : (launchedAtStartup ? "Later" : "Cancel")),
                btn -> close()
        ).dimensions(innerX + (btnW + btnGap) * 2, btnY, btnW, 20).build());
    }

    private TextFieldWidget createSecretField(int x, int y, int width, String name, String value) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, width, 16, Text.literal(name));
        field.setMaxLength(256);
        field.setText(value == null ? "" : value);
        field.setRenderTextProvider((text, firstCharIndex) -> {
            if (revealKeys || text == null || text.isEmpty()) {
                return OrderedText.styledForwardsVisitedString(text == null ? "" : text, Style.EMPTY);
            }
            return OrderedText.styledForwardsVisitedString("*".repeat(text.length()), Style.EMPTY);
        });
        return field;
    }

    private TextFieldWidget createPlainField(int x, int y, int width, int maxLen, String name, String value) {
        TextFieldWidget field = new TextFieldWidget(this.textRenderer, x, y, width, 16, Text.literal(name));
        field.setMaxLength(maxLen);
        field.setText(value == null ? "" : value);
        return field;
    }

    private void saveAndClose(boolean forceLocal) {
        ModConfig cfg = ModConfig.get();
        cfg.excuseMode = forceLocal ? ModConfig.ExcuseProviderMode.LOCAL : excuseMode;
        cfg.voiceSttMode = voiceSttMode;
        cfg.geminiApiKey = geminiKeyField.getText().trim();
        cfg.geminiModel = geminiModelField.getText().trim().isEmpty() ? "gemini-2.5-flash" : geminiModelField.getText().trim();
        cfg.grokApiKey = grokKeyField.getText().trim();
        cfg.grokModel = grokModelField.getText().trim().isEmpty() ? "grok-3-mini" : grokModelField.getText().trim();
        cfg.whisperApiKey = whisperKeyField.getText().trim();
        // Once user explicitly completes setup via Save or Local, stop nagging on next startup unless re-enabled
        cfg.showApiSetupOnLaunch = (launchedAtStartup && !showOnLaunchTouched) ? false : showOnLaunch;
        cfg.sanitize();
        ModConfig.save();

        this.statusMessage = ru ? "Сохранено!" : "Saved!";
        this.statusColor = 0x52B788;
        close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        // Festive dark pine & gold card
        ctx.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, 0xEEFFD166);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF0122620);

        // Title & subtitle
        String title = ru ? "§6§l🎄 Santa Sneak — Настройка API" : "§6§l🎄 Santa Sneak — API Setup";
        ctx.drawCenteredTextWithShadow(this.textRenderer, title, panelX + panelW / 2, panelY + 8, 0xFFFFFF);

        String subtitle = ru
                ? "§7Укажите ключи Gemini / Grok / Whisper (или оставьте пустым для офлайн-режима)"
                : "§7Enter Gemini / Grok / Whisper keys (or leave empty for offline mode)";
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(subtitle, panelW - 16),
                panelX + panelW / 2, panelY + 20, 0xCCCCCC);

        int innerX = panelX + 12;
        int modelX = innerX + (int) ((panelW - 24) * 0.63) + 2;

        // Labels above input rows
        ctx.drawTextWithShadow(this.textRenderer, ru ? "§eGemini API Key" : "§eGemini API Key", innerX, panelY + 56, 0xFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, ru ? "§7Модель Gemini" : "§7Gemini Model", modelX, panelY + 56, 0xFFFFFF);

        ctx.drawTextWithShadow(this.textRenderer, ru ? "§eGrok (xAI) API Key" : "§eGrok (xAI) API Key", innerX, panelY + 89, 0xFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, ru ? "§7Модель Grok" : "§7Grok Model", modelX, panelY + 89, 0xFFFFFF);

        ctx.drawTextWithShadow(this.textRenderer, ru ? "§eWhisper API Key §7(опц.)" : "§eWhisper API Key §7(opt.)", innerX, panelY + 122, 0xFFFFFF);
        ctx.drawTextWithShadow(this.textRenderer, ru ? "§7Меню при запуске" : "§7Startup Menu", modelX, panelY + 122, 0xFFFFFF);

        // Local privacy hint
        String note = ru
                ? "§7Ключи хранятся только локально в config/santasneak.json  •  Клавиша: [O]  •  /santa config"
                : "§7Keys stay local in config/santasneak.json  •  Key: [O]  •  /santa config";
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(note, panelW - 16),
                panelX + panelW / 2, panelY + 162, 0xBBBBBB);

        if (!statusMessage.isEmpty()) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, statusMessage, panelX + panelW / 2, panelY + 173, statusColor);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return true;
    }

    private Text getExcuseModeLabel() {
        return Text.literal((ru ? "ИИ: §e" : "AI: §e") + excuseMode.name());
    }

    private Text getVoiceModeLabel() {
        return Text.literal((ru ? "STT: §b" : "STT: §b") + voiceSttMode.name());
    }

    private Text getShowOnLaunchLabel() {
        if (ru) {
            return Text.literal(showOnLaunch ? "§aВКЛ" : "§7ВЫКЛ");
        }
        return Text.literal(showOnLaunch ? "§aON" : "§7OFF");
    }
}
