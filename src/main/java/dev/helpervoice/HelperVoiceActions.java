package dev.helpervoice;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HelperVoiceActions {
    private static final Pattern GIVE = Pattern.compile(
        "^(?:please\\s+)?give(?:\\s+me)?\\s+(?:(\\d+)\\s+)?(.+?)$",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern PLACE = Pattern.compile(
        "^(?:please\\s+)?place\\s+(?:a\\s+|an\\s+)?(.+?)(?:\\s+block)?$",
        Pattern.CASE_INSENSITIVE
    );

    private HelperVoiceActions() {}

    public static String tryExecute(String raw) {
        String input = raw == null ? "" : raw.trim();
        MinecraftClient client = MinecraftClient.getInstance();
        MinecraftServer server = client.getServer();

        if (input.equalsIgnoreCase("set time to day") || input.equalsIgnoreCase("make it daytime")) {
            if (server == null || client.player == null) return "Direct world actions currently work in single-player worlds only.";
            var playerId = client.player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) player.getServerWorld().setTimeOfDay(1000L);
            });
            return "Setting the in-game time to day…";
        }

        Matcher give = GIVE.matcher(input);
        if (give.matches()) {
            if (server == null || client.player == null) return "Giving items directly is available in single-player worlds only. Multiplayer servers control their own inventories.";
            int count = 1;
            try {
                if (give.group(1) != null) count = Integer.parseInt(give.group(1));
            } catch (NumberFormatException ignored) {
                return "That item count is not valid.";
            }
            if (count < 1 || count > 64) return "Choose an item count from 1 to 64.";
            String itemName = normalizeId(give.group(2));
            Identifier id = Identifier.tryParse(itemName);
            if (id == null || !Registries.ITEM.containsId(id)) return "I couldn't find that item: " + give.group(2);
            Item item = Registries.ITEM.get(id);
            ItemStack stack = new ItemStack(item, count);
            var playerId = client.player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) {
                    boolean inserted = player.getInventory().insertStack(stack);
                    if (!inserted && !stack.isEmpty()) player.dropItem(stack, false);
                }
            });
            return "Giving you " + count + " " + itemName.replace(':', ' ') + "…";
        }

        Matcher place = PLACE.matcher(input);
        if (place.matches()) {
            if (server == null || client.player == null) return "Placing blocks directly is available in single-player worlds only.";
            if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
                return "Look at a block first, then say “place stone”.";
            }
            String blockName = normalizeId(place.group(1));
            Identifier id = Identifier.tryParse(blockName);
            if (id == null || !Registries.BLOCK.containsId(id)) return "I couldn't find that block: " + place.group(1);
            Block block = Registries.BLOCK.get(id);
            BlockPos target = hit.getBlockPos().offset(hit.getSide());
            var playerId = client.player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) {
                    player.getServerWorld().setBlockState(target, block.getDefaultState());
                }
            });
            return "Placing " + blockName.replace(':', ' ') + "…";
        }

        return null;
    }

    private static String normalizeId(String name) {
        String value = name.trim().toLowerCase(Locale.ROOT)
            .replace(' ', '_')
            .replace('-', '_');
        value = value.replaceFirst("^(?:a|an)_", "");
        if (value.endsWith("_logs")) value = value.substring(0, value.length() - 1);
        else if (value.endsWith("_diamonds")) value = value.substring(0, value.length() - 1);
        else if (value.endsWith("ies")) value = value.substring(0, value.length() - 3) + "y";
        else if (value.endsWith("oes")) value = value.substring(0, value.length() - 2);
        else if (value.endsWith("s") && !value.endsWith("ss") && !value.endsWith("us") && !value.endsWith("is")) {
            value = value.substring(0, value.length() - 1);
        }
        if (!value.contains(":")) value = "minecraft:" + value;
        return value;
    }
}
