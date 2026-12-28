package dev.helpervoice;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class HelperVoiceScreen extends Screen {
    public HelperVoiceScreen() { super(Text.literal("HelperVoice")); }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int centerX = this.width / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("HelperVoice"), centerX, 42, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Offline voice engine: not connected"), centerX, 68, 0xFFCC66);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Prototype UI — voice recognition is not implemented yet."), centerX, 90, 0xCCCCCC);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Use /helpervoice to open this screen"), centerX, 116, 0xAAAAAA);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
