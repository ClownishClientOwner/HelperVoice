package dev.helpervoice;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HelperVoiceActions {
    private static final Pattern GIVE = Pattern.compile(
        "^(?:please\\s+)?(?:give|get|spawn|add)(?:\\s+me)?\\s+(?:(\\d+)\\s+)?(.+?)$",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern PLACE = Pattern.compile(
        "^(?:please\\s+)?(?:place|put|set)\\s+(?:a\\s+|an\\s+)?(.+?)(?:\\s+block)?$",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SUMMON = Pattern.compile(
        "^(?:please\\s+)?(?:summon|spawn)\\s+(?:a\\s+|an\\s+)?([a-z0-9_: -]+)$",
        Pattern.CASE_INSENSITIVE
    );

    private HelperVoiceActions() {}

    public static String tryExecute(String raw) {
        String input = raw == null ? "" : raw.trim();
        MinecraftClient client = MinecraftClient.getInstance();
        MinecraftServer server = client.getServer();
        if (client.player == null || client.world == null) return null;

        if (isOneOf(input, "set time to day", "make it daytime", "day")) {
            if (server == null) return singlePlayerOnly();
            var playerId = client.player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) ((ServerWorld) player.getWorld()).setTimeOfDay(1000L);
            });
            return "Setting the in-game time to day.";
        }
        if (isOneOf(input, "clear weather", "stop raining", "make the weather clear")) {
            if (server == null) return singlePlayerOnly();
            var playerId = client.player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) ((ServerWorld) player.getWorld()).setWeather(0, 6000, false, false);
            });
            return "Clearing the weather.";
        }
        if (isOneOf(input, "switch to creative", "gamemode creative", "change to creative mode")) {
            return changeMode(server, client, GameMode.CREATIVE);
        }
        if (isOneOf(input, "switch to survival", "gamemode survival", "change to survival mode")) {
            return changeMode(server, client, GameMode.SURVIVAL);
        }
        if (isOneOf(input, "switch to adventure", "gamemode adventure")) {
            return changeMode(server, client, GameMode.ADVENTURE);
        }
        if (isOneOf(input, "switch to spectator", "gamemode spectator")) {
            return changeMode(server, client, GameMode.SPECTATOR);
        }
        if (isOneOf(input, "how many items do i have", "check my inventory", "read my inventory")) {
            int occupied = 0;
            int total = 0;
            for (int i = 0; i < client.player.getInventory().size(); i++) {
                ItemStack stack = client.player.getInventory().getStack(i);
                if (!stack.isEmpty()) {
                    occupied++;
                    total += stack.getCount();
                }
            }
            return "Your inventory has " + occupied + " occupied slots containing " + total + " items.";
        }

        Matcher give = GIVE.matcher(input);
        if (give.matches() && !input.toLowerCase(Locale.ROOT).matches("^(summon|spawn)\\s+.*")) {
            if (server == null) return "Direct item changes are available in single-player. Multiplayer servers control inventory changes.";
            int count = 1;
            try {
                if (give.group(1) != null) count = Integer.parseInt(give.group(1));
            } catch (NumberFormatException ignored) {
                return "That item count is not valid.";
            }
            if (count < 1 || count > 2304) return "Choose a count from 1 to 2304.";
            String itemName = normalizeId(give.group(2));
            Identifier id = Identifier.tryParse(itemName);
            if (id == null || !Registries.ITEM.containsId(id)) return "I couldn't find that item in the loaded item registry: " + give.group(2);
            Item item = Registries.ITEM.get(id);
            var playerId = client.player.getUuid();
            final int amount = count;
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) {
                    int remaining = amount;
                    while (remaining > 0) {
                        int stackSize = Math.min(remaining, item.getMaxCount());
                        ItemStack stack = new ItemStack(item, stackSize);
                        if (!player.getInventory().insertStack(stack) && !stack.isEmpty()) {
                            player.dropItem(stack, false);
                        }
                        remaining -= stackSize;
                    }
                }
            });
            return "Giving you " + count + " " + itemName + ".";
        }

        Matcher place = PLACE.matcher(input);
        if (place.matches()) {
            if (server == null) return "Direct block placement is available in single-player only.";
            if (!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
                return "Look at a block first, then say “place stone”.";
            }
            String blockName = normalizeId(place.group(1));
            Identifier id = Identifier.tryParse(blockName);
            if (id == null || !Registries.BLOCK.containsId(id)) return "I couldn't find that block in the loaded block registry: " + place.group(1);
            Block block = Registries.BLOCK.get(id);
            BlockPos target = hit.getBlockPos().offset(hit.getSide());
            var playerId = client.player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null && ((ServerWorld) player.getWorld()).getWorldBorder().contains(target)) {
                    ((ServerWorld) player.getWorld()).setBlockState(target, block.getDefaultState());
                }
            });
            return "Placing " + blockName + ".";
        }

        Matcher summon = SUMMON.matcher(input);
        if (summon.matches()) {
            if (server == null) return "Direct entity spawning is available in single-player only.";
            String entityName = normalizeId(summon.group(1));
            Identifier id = Identifier.tryParse(entityName);
            if (id == null || !Registries.ENTITY_TYPE.containsId(id)) return "I couldn't find that entity: " + summon.group(1);
            EntityType<?> type = Registries.ENTITY_TYPE.get(id);
            var playerId = client.player.getUuid();
            server.execute(() -> {
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
                if (player != null) {
                    Entity entity = type.create(((ServerWorld) player.getWorld()));
                    if (entity != null) {
                        entity.refreshPositionAndAngles(player.getX() + 1.5, player.getY(), player.getZ(), player.getYaw(), 0);
                        ((ServerWorld) player.getWorld()).spawnEntity(entity);
                    }
                }
            });
            return "Summoning " + entityName + ".";
        }
        return null;
    }

    private static String changeMode(MinecraftServer server, MinecraftClient client, GameMode mode) {
        if (server == null) return singlePlayerOnly();
        var playerId = client.player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(playerId);
            if (player != null) player.changeGameMode(mode);
        });
        return "Switching to " + mode.getId() + " mode.";
    }

    private static boolean isOneOf(String input, String... choices) {
        for (String choice : choices) if (input.equalsIgnoreCase(choice)) return true;
        return false;
    }

    private static String singlePlayerOnly() {
        return "That direct action currently works in single-player worlds only. Multiplayer servers control their own world and permissions.";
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
