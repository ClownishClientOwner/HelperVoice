package dev.helpervoice;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class HelperVoiceScreen extends Screen {
    private TextFieldWidget commandField;
    private final List<String> history = new ArrayList<>();
    private String latestResponse = "Offline assistant shell ready. Voice capture is not connected yet.";

    public HelperVoiceScreen() { super(Text.literal("HelperVoice")); }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        commandField = new TextFieldWidget(this.textRenderer, centerX - 120, 112, 240, 20, Text.literal("Type a command"));
        commandField.setMaxLength(160);
        commandField.setPlaceholder(Text.literal("Try: help, time, coordinates"));
        this.addDrawableChild(commandField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Run"), button -> runCommand())
            .dimensions(centerX - 120, 140, 115, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Clear history"), button -> {
            history.clear();
            latestResponse = "History cleared.";
        }).dimensions(centerX + 5, 140, 115, 20).build());
        this.setInitialFocus(commandField);
    }

    private void runCommand() {
        String input = commandField.getText().trim();
        if (input.isEmpty()) return;
        latestResponse = HelperVoiceCommands.execute(input);
        history.add("> " + input);
        history.add(latestResponse);
        while (history.size() > 8) history.remove(0);
        commandField.setText("");
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 && commandField.isFocused()) {
            runCommand();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        int centerX = this.width / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("HelperVoice"), centerX, 38, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Offline-first assistant • prototype"), centerX, 56, 0xA8D8FF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Microphone: not connected"), centerX, 76, 0xFFCC66);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(latestResponse), centerX, 94, 0xFFFFFF);

        int y = 174;
        for (String line : history) {
            context.drawTextWithShadow(this.textRenderer, Text.literal(line), centerX - 120, y, 0xCCCCCC);
            y += 12;
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
