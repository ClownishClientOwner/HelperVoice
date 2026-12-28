package dev.helpervoice;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class HelperVoiceClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(literal("helpervoice")
                .executes(context -> {
                    MinecraftClient.getInstance().setScreen(new HelperVoiceScreen());
                    return 1;
                })
                .then(literal("status").executes(context -> {
                    context.getSource().sendFeedback(Text.literal("HelperVoice prototype is loaded. Voice recognition is not connected yet."));
                    return 1;
                }))));
    }
}
