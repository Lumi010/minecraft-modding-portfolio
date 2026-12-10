package io.github.lumi010.rescuebeacon;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class RescueBeacon implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("rescue_beacon");
    private static final Gson GSON = new Gson();
    private static final Type SAVE_TYPE = new TypeToken<Map<UUID, Beacon>>() {}.getType();
    private static final int WARMUP_TICKS = 60;
    private static final int COOLDOWN_TICKS = 200;
    private final Map<UUID, Beacon> beacons = new HashMap<>();
    private final Map<UUID, Integer> recalls = new HashMap<>();
    private final Map<UUID, Integer> cooldowns = new HashMap<>();
    private Path saveFile;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(this::load);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            beacons.clear();
            recalls.clear();
            cooldowns.clear();
            saveFile = null;
        });
        UseBlockCallback.EVENT.register((actor, level, hand, hit) -> {
            if (!(actor instanceof ServerPlayer player) || !usesCompass(player, hand)
                    || !level.getBlockState(hit.getBlockPos()).is(Blocks.BEACON)) {
                return InteractionResult.PASS;
            }
            bind(player, hit.getBlockPos());
            return InteractionResult.SUCCESS;
        });
        UseItemCallback.EVENT.register((actor, level, hand) -> {
            if (!(actor instanceof ServerPlayer player) || !usesCompass(player, hand)) {
                return InteractionResult.PASS;
            }
            startRecall(player, player.level().getServer().getTickCount());
            return InteractionResult.SUCCESS;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
            if (damage > 0 && entity instanceof ServerPlayer player && recalls.remove(player.getUUID()) != null) {
                tell(player, "Recall interrupted by damage.");
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        LOGGER.info("Rescue Beacon loaded");
    }

    private static boolean usesCompass(ServerPlayer player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND && !player.isSpectator()
                && player.isShiftKeyDown() && player.getItemInHand(hand).is(Items.COMPASS);
    }

    private void load(MinecraftServer server) {
        Path path = server.getWorldPath(LevelResource.ROOT).resolve("rescue-beacon.json");
        try {
            if (Files.exists(path)) {
                Map<UUID, Beacon> saved = GSON.fromJson(Files.readString(path), SAVE_TYPE);
                if (saved == null || saved.values().stream().anyMatch(beacon -> beacon == null || beacon.dimension() == null)) {
                    throw new IllegalArgumentException("Invalid beacon save data");
                }
                beacons.putAll(saved);
            }
            saveFile = path;
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Could not load beacon bindings from {}", path, exception);
        }
    }

    private void bind(ServerPlayer player, BlockPos position) {
        if (saveFile == null) {
            tell(player, "Beacon storage is unavailable.");
            return;
        }
        UUID id = player.getUUID();
        Beacon beacon = new Beacon(player.level().dimension().identifier().toString(), position.asLong());
        Map<UUID, Beacon> updated = new HashMap<>(beacons);
        updated.put(id, beacon);
        try {
            Path temporary = saveFile.resolveSibling("rescue-beacon.json.tmp");
            Files.writeString(temporary, GSON.toJson(updated, SAVE_TYPE));
            Files.move(temporary, saveFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            beacons.put(id, beacon);
            recalls.remove(id);
            tell(player, "Rescue beacon bound.");
        } catch (IOException exception) {
            LOGGER.error("Could not save beacon binding", exception);
            tell(player, "Could not save your beacon.");
        }
    }

    private void startRecall(ServerPlayer player, int currentTick) {
        UUID id = player.getUUID();
        if (destination(player) == null) {
            return;
        }
        if (recalls.containsKey(id)) {
            tell(player, "Recall already in progress.");
        } else if (cooldowns.containsKey(id)) {
            tell(player, "Recall is cooling down.");
        } else {
            recalls.put(id, currentTick + WARMUP_TICKS);
            tell(player, "Recalling in 3 seconds. Damage cancels the recall.");
        }
    }

    private void tick(MinecraftServer server) {
        int currentTick = server.getTickCount();
        cooldowns.values().removeIf(until -> currentTick - until >= 0);
        var entries = recalls.entrySet().iterator();
        while (entries.hasNext()) {
            var recall = entries.next();
            ServerPlayer player = server.getPlayerList().getPlayer(recall.getKey());
            if (player == null || !player.isAlive() || player.isSpectator()) {
                entries.remove();
            } else if (currentTick - recall.getValue() >= 0) {
                entries.remove();
                BlockPos arrival = destination(player);
                if (arrival != null && player.teleportTo(player.level(), arrival.getX() + 0.5,
                        arrival.getY(), arrival.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true)) {
                    player.resetFallDistance();
                    cooldowns.put(player.getUUID(), currentTick + COOLDOWN_TICKS);
                    tell(player, "Returned to your rescue beacon.");
                }
            }
        }
    }

    private BlockPos destination(ServerPlayer player) {
        Beacon beacon = beacons.get(player.getUUID());
        var level = player.level();
        if (beacon == null) {
            tell(player, "Sneak and right-click a beacon with a compass to bind it.");
            return null;
        }
        if (!level.dimension().identifier().toString().equals(beacon.dimension())) {
            tell(player, "Your rescue beacon is in another dimension.");
            return null;
        }
        BlockPos position = BlockPos.of(beacon.position());
        if (!level.getWorldBorder().isWithinBounds(position)
                || !level.getBlockState(position).is(Blocks.BEACON)
                || !level.isEmptyBlock(position.above()) || !level.isEmptyBlock(position.above(2))) {
            tell(player, "Your rescue beacon is missing or obstructed.");
            return null;
        }
        return position.above();
    }

    private static void tell(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text), true);
    }

    private record Beacon(String dimension, long position) {}
}
