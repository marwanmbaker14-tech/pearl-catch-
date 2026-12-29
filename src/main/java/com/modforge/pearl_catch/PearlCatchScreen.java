package com.modforge.pearl_catch;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class PearlCatchScreen extends Screen {
    private final Screen parent;
    private final PearlCatchConfig config;

    private ButtonWidget togglePearlCatchBtn;
    private ButtonWidget autoComboBtn;
    private ButtonWidget elytraModeBtn;
    private ButtonWidget delayTicksBtn;
    private ButtonWidget autoReturnBtn;
    private ButtonWidget showHudBtn;

    public PearlCatchScreen(Screen parent, PearlCatchConfig config) {
        super(Text.translatable("screen.pearl_catch.title"));
        this.parent = parent;
        this.config = config;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int buttonX = centerX + 12;
        int buttonWidth = 148;
        int rowHeight = 26;
        int startY = 56;

        // Main toggle button right next to "حركة بيرل كاتش"
        this.togglePearlCatchBtn = ButtonWidget.builder(toggleText(config.enabled), button -> {
            config.enabled = !config.enabled;
            button.setMessage(toggleText(config.enabled));
            config.save();
        }).dimensions(buttonX, startY, buttonWidth, 20).build();
        this.addDrawableChild(this.togglePearlCatchBtn);

        // Auto-combo when throwing an Ender Pearl normally
        this.autoComboBtn = ButtonWidget.builder(autoModeText(config.autoComboOnPearlThrow), button -> {
            config.autoComboOnPearlThrow = !config.autoComboOnPearlThrow;
            button.setMessage(autoModeText(config.autoComboOnPearlThrow));
            config.save();
        }).dimensions(buttonX, startY + rowHeight, buttonWidth, 20).build();
        this.addDrawableChild(this.autoComboBtn);

        // Elytra mid-air mode
        this.elytraModeBtn = ButtonWidget.builder(toggleText(config.elytraMidAirMode), button -> {
            config.elytraMidAirMode = !config.elytraMidAirMode;
            button.setMessage(toggleText(config.elytraMidAirMode));
            config.save();
        }).dimensions(buttonX, startY + rowHeight * 2, buttonWidth, 20).build();
        this.addDrawableChild(this.elytraModeBtn);

        // Tick delay between Ender Pearl and Wind Charge (0..5 ticks)
        this.delayTicksBtn = ButtonWidget.builder(delayText(config.delayTicks), button -> {
            config.delayTicks = (config.delayTicks + 1) % 6;
            button.setMessage(delayText(config.delayTicks));
            config.save();
        }).dimensions(buttonX, startY + rowHeight * 3, buttonWidth, 20).build();
        this.addDrawableChild(this.delayTicksBtn);

        // Auto-return to previous hotbar slot
        this.autoReturnBtn = ButtonWidget.builder(toggleText(config.autoReturnSlot), button -> {
            config.autoReturnSlot = !config.autoReturnSlot;
            button.setMessage(toggleText(config.autoReturnSlot));
            config.save();
        }).dimensions(buttonX, startY + rowHeight * 4, buttonWidth, 20).build();
        this.addDrawableChild(this.autoReturnBtn);

        // HUD indicator visibility
        this.showHudBtn = ButtonWidget.builder(toggleText(config.showHud), button -> {
            config.showHud = !config.showHud;
            button.setMessage(toggleText(config.showHud));
            config.save();
        }).dimensions(buttonX, startY + rowHeight * 5, buttonWidth, 20).build();
        this.addDrawableChild(this.showHudBtn);

        // Save & Close
        this.addDrawableChild(
            ButtonWidget.builder(Text.literal("حفظ وإغلاق / Done"), button -> close())
                .dimensions(centerX - 80, startY + rowHeight * 6 + 10, 160, 22)
                .build()
        );
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int labelX = centerX - 165;
        int rowHeight = 26;
        int startY = 62;

        context.drawCenteredTextWithShadow(
            this.textRenderer,
            Text.literal("حركة بيرل كاتش — Pearl Catch Mod"),
            centerX,
            24,
            0x1BD96A
        );

        context.drawTextWithShadow(this.textRenderer, Text.literal("حركة بيرل كاتش"), labelX, startY, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal("تلقائي عند رمي البيرل"), labelX, startY + rowHeight, 0xE2E8F0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("وضع الإليترا في الهواء"), labelX, startY + rowHeight * 2, 0xE2E8F0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("توقيت الويند تشارج"), labelX, startY + rowHeight * 3, 0xE2E8F0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("الرجوع للسلاح السابق"), labelX, startY + rowHeight * 4, 0xE2E8F0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("مؤشر الحالة (HUD)"), labelX, startY + rowHeight * 5, 0xE2E8F0);
    }

    @Override
    public void close() {
        config.save();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    private static Text toggleText(boolean active) {
        return Text.literal(active ? "شغال ✓ (ON)" : "متوقف ✗ (OFF)");
    }

    private static Text autoModeText(boolean auto) {
        return Text.literal(auto ? "تلقائي + زر الاختصار" : "زر الاختصار فقط");
    }

    private static Text delayText(int ticks) {
        if (ticks == 0) {
            return Text.literal("0 ticks (فوري)");
        }
        return Text.literal(ticks + " tick (" + (ticks * 50) + "ms)");
    }
}