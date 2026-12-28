package dev.helpervoice;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class HelperVoiceScreen extends Screen {
    private TextFieldWidget commandField;
    private ButtonWidget voiceButton;
    // Keep the desktop adapter out of this class's type signatures so Android
    // can safely load the screen even when javax.sound.sampled is unavailable.
    private Object voiceInput;
    private final List<String> history = new ArrayList<>();
    private String latestResponse = "Text commands ready.";
    private String microphoneStatus = "Microphone: off";
    private boolean androidPlatform;

    public HelperVoiceScreen() { super(Text.literal("HelperVoice")); }

    @Override
    protected void init() {
        androidPlatform = isAndroid();
        int centerX = this.width / 2;
        commandField = new TextFieldWidget(this.textRenderer, centerX - 120, 112, 240, 20, Text.literal("Type a command"));
        commandField.setMaxLength(160);
        commandField.setPlaceholder(Text.literal("Try: help, time, coordinates"));
        this.addDrawableChild(commandField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Run"), button -> runCommand())
            .dimensions(centerX - 120, 140, 75, 20).build());
        voiceButton = this.addDrawableChild(ButtonWidget.builder(
            Text.literal(androidPlatform ? "Voice unavailable" : "Start voice"), button -> toggleVoice())
            .dimensions(centerX - 40, 140, 105, 20).build());
        voiceButton.active = true;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Clear"), button -> {
            history.clear();
            latestResponse = "History cleared.";
        }).dimensions(centerX + 70, 140, 50, 20).build());
        if (androidPlatform) {
            microphoneStatus = "Android voice adapter is not included in this build yet.";
        }
        this.setInitialFocus(commandField);
    }

    private static boolean isAndroid() {
        try {
            Class.forName("android.os.Build", false, HelperVoiceScreen.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    private void toggleVoice() {
        if (androidPlatform) return;
        try {
            if (voiceInput != null && (boolean) voiceInput.getClass().getMethod("isRunning").invoke(voiceInput)) {
                voiceInput.getClass().getMethod("close").invoke(voiceInput);
                voiceInput = null;
                microphoneStatus = "Microphone: off";
                voiceButton.setMessage(Text.literal("Start voice"));
                return;
            }

            String adapterName = androidPlatform\n                ? "dev.helpervoice.AndroidVoiceInput"\n                : "dev.helpervoice.DesktopVoiceInput";\n            Class<?> adapter = Class.forName(adapterName);
            Constructor<?> constructor = adapter.getConstructor(MinecraftClient.class, Consumer.class);
            Consumer<String> listener = message -> {
                microphoneStatus = message;
                latestResponse = message;
                history.add(message);
                while (history.size() > 8) history.remove(0);
                if (voiceButton != null && voiceInput != null) {
                    try {
                        boolean active = (boolean) voiceInput.getClass().getMethod("isRunning").invoke(voiceInput);
                        if (!active) voiceButton.setMessage(Text.literal("Start voice"));
                    } catch (ReflectiveOperationException ignored) {
                        voiceButton.setMessage(Text.literal("Start voice"));
                    }
                }
            };
            voiceInput = constructor.newInstance(MinecraftClient.getInstance(), listener);
            boolean started = (boolean) adapter.getMethod("start").invoke(voiceInput);
            if (started) {
                microphoneStatus = "Listening for “Hey HelperVoice”";
                voiceButton.setMessage(Text.literal("Stop voice"));
            } else {
                voiceInput = null;
                voiceButton.setMessage(Text.literal("Start voice"));
            }
        } catch (Throwable error) {
            voiceInput = null;
            microphoneStatus = "Desktop voice adapter unavailable: " + error.getClass().getSimpleName();
            voiceButton.setMessage(Text.literal("Start voice"));
        }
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
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("HelperVoice"), centerX, 30, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Offline assistant • Vosk local model"), centerX, 48, 0xA8D8FF);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(microphoneStatus), centerX, 68, 0xFFCC66);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(latestResponse), centerX, 88, 0xFFFFFF);

        int y = 174;
        for (String line : history) {
            context.drawTextWithShadow(this.textRenderer, Text.literal(line), centerX - 120, y, 0xCCCCCC);
            y += 12;
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (voiceInput != null) {
            try {
                Method close = voiceInput.getClass().getMethod("close");
                close.invoke(voiceInput);
            } catch (ReflectiveOperationException ignored) { }
            voiceInput = null;
        }
        super.close();
    }

    @Override
    public boolean shouldPause() { return false; }
}
