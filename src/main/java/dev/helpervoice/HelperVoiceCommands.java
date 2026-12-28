package dev.helpervoice;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.Locale;

public final class HelperVoiceCommands {
    private HelperVoiceCommands() {}

    public static String execute(String raw) {
        String command = raw == null ? "" : raw.trim();
        if (command.isEmpty()) return "Type a command. Try: help";

        String normalized = command.toLowerCase(Locale.ROOT);
        MinecraftClient client = MinecraftClient.getInstance();

        String actionResult = HelperVoiceActions.tryExecute(command);
        if (actionResult != null) return actionResult;

        if (normalized.equals("help") || normalized.equals("what can you do")) {
            return "Try: give 32 oak planks, place a crafting table, summon a cow, check my inventory, set time to day, clear weather, switch to creative, coordinates, health, close. Item, block, and entity lookup uses loaded registries, including modded content. Direct world changes are single-player only.";
        }
        if (normalized.equals("time") || normalized.equals("what time is it in game")) {
            if (client.world == null) return "You are not in a world right now.";
            long ticks = client.world.getTimeOfDay() % 24000L;
            long hours = ((ticks / 1000L + 6L) % 24L);
            long minutes = (ticks % 1000L) * 60L / 1000L;
            return String.format(Locale.ROOT, "In-game time: %02d:%02d", hours, minutes);
        }
        if (normalized.equals("coordinates") || normalized.equals("where am i")) {
            if (client.player == null) return "You are not in a world right now.";
            return String.format(Locale.ROOT, "Coordinates: %.1f, %.1f, %.1f",
                client.player.getX(), client.player.getY(), client.player.getZ());
        }
        if (normalized.equals("health") || normalized.equals("how much health do i have")) {
            if (client.player == null) return "You are not in a world right now.";
            return String.format(Locale.ROOT, "Health: %.1f of %.1f",
                client.player.getHealth(), client.player.getMaxHealth());
        }
        if (normalized.equals("close") || normalized.equals("close helpervoice")) {
            client.setScreen(null);
            return "Closing HelperVoice.";
        }
        return "I don't know that command yet. Type 'help' to see the available commands.";
    }
}
