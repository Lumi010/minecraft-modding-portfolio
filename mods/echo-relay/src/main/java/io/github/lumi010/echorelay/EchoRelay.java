package io.github.lumi010.echorelay;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.UUID;

public final class EchoRelay implements ModInitializer {
    static final ResourceKey<Level> VAULT = ResourceKey.create(
            Registries.DIMENSION, Identifier.fromNamespaceAndPath("echo_relay", "vault"));
    static final Identifier VAULT_KEY_ID = Identifier.fromNamespaceAndPath("echo_relay", "vault_key");

    private Session active;

    @Override
    public void onInitialize() {
        var itemKey = ResourceKey.create(Registries.ITEM, VAULT_KEY_ID);
        Registry.register(BuiltInRegistries.ITEM, itemKey, new VaultKey(new Item.Properties().setId(itemKey).stacksTo(1)));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                dispatcher.register(Commands.literal("echorelay")
                        .executes(context -> enter(context.getSource().getPlayerOrException()))
                        .then(Commands.literal("demo")
                                .executes(context -> enter(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("record")
                                .executes(context -> record(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("play")
                                .executes(context -> play(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("reset")
                                .executes(context -> reset(context.getSource().getPlayerOrException())))
                        .then(Commands.literal("leave")
                                .executes(context -> leave(context.getSource().getPlayerOrException())))));

        UseBlockCallback.EVENT.register((actor, level, hand, hit) -> {
            if (!(actor instanceof ServerPlayer player) || hand != InteractionHand.MAIN_HAND
                    || active == null || !active.contains(player)) {
                return InteractionResult.PASS;
            }
            if (hit.getBlockPos().equals(VaultRoom.RECORD_BUTTON)) {
                record(player);
            } else if (hit.getBlockPos().equals(VaultRoom.PLAY_BUTTON)) {
                play(player);
            } else {
                return InteractionResult.PASS;
            }
            return InteractionResult.SUCCESS;
        });

        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (active != null && active.owner().equals(handler.player.getUUID())) {
                release();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> active = null);
        LoggerFactory.getLogger("echo_relay").info("Echo Relay loaded");
    }

    private int enter(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        ServerLevel vault = server.getLevel(VAULT);
        if (vault == null) {
            return instruction(player, "The vault is unavailable. Create a world with Echo Relay installed.");
        }
        if (player.isSpectator() || player.isPassenger()) {
            return instruction(player, "Enter the vault on foot.");
        }
        if (active != null) {
            if (active.contains(player)) {
                return instruction(player, "The vault is already active. Use /echorelay reset to restart.");
            }
            return instruction(player, "The vault is in use.");
        }
        if (vault.players().stream().anyMatch(other -> !other.getUUID().equals(player.getUUID()))) {
            return instruction(player, "Wait for the other player to leave the vault.");
        }

        Arrival original = player.level() == vault ? spawn(server)
                : new Arrival(player.level(), player.position(), player.getYRot(), player.getXRot());
        VaultRoom room = new VaultRoom(vault);
        room.build();
        if (!move(player, vault, VaultRoom.ENTRY, 180, 0)) {
            return instruction(player, "Could not enter the vault.");
        }
        active = new Session(player.getUUID(), original, room, new RelayTimeline());
        player.sendSystemMessage(Component.literal("ECHO RELAY").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("Press the blue console, then stand on the blue plate until the recording ends."));
        player.sendSystemMessage(Component.literal("Press the gold console to replay. Stand on the gold plate while your echo holds blue."));
        player.sendSystemMessage(Component.literal("Commands: /echorelay record, play, reset, leave"));
        return 1;
    }

    private int record(ServerPlayer player) {
        if (active == null || !active.contains(player)) {
            return instruction(player, "Enter the vault with /echorelay demo.");
        }
        if (!active.timeline().startRecording()) {
            return instruction(player, "Wait for this run to finish, or use /echorelay reset.");
        }
        move(player, active.room().level(), VaultRoom.ENTRY, 180, 0);
        active.room().reset();
        action(player, "REC  •  Reach the blue plate and hold it", ChatFormatting.AQUA);
        return 1;
    }

    private int play(ServerPlayer player) {
        if (active == null || !active.contains(player)) {
            return instruction(player, "Enter the vault with /echorelay demo.");
        }
        if (!active.timeline().startPlayback()) {
            return instruction(player, "Finish recording an echo before playing it.");
        }
        action(player, "PLAY  •  Meet your echo on the gold plate", ChatFormatting.GOLD);
        return 1;
    }

    private int reset(ServerPlayer player) {
        if (active == null || !active.contains(player)) {
            return instruction(player, "Enter the vault with /echorelay demo.");
        }
        move(player, active.room().level(), VaultRoom.ENTRY, 180, 0);
        active.timeline().reset();
        active.room().reset();
        action(player, "Reset  •  Press the blue console to record", ChatFormatting.AQUA);
        return 1;
    }

    private int leave(ServerPlayer player) {
        if (!player.level().dimension().equals(VAULT)) {
            return instruction(player, "You are outside the vault.");
        }
        Session session = active;
        boolean ownsRoom = session != null && session.contains(player);
        Arrival target = ownsRoom ? session.original() : spawn(player.level().getServer());
        if (!move(player, target.level(), target.position(), target.yaw(), target.pitch())) {
            return instruction(player, "Could not leave the vault.");
        }
        if (ownsRoom) {
            release();
        }
        return 1;
    }

    private void tick(MinecraftServer server) {
        Session session = active;
        if (session == null) {
            return;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(session.owner());
        if (player == null || !player.isAlive() || !session.contains(player)) {
            release();
            return;
        }

        switch (session.timeline().phase()) {
            case RECORDING -> capture(player, session);
            case PLAYING -> advance(player, session, server.getTickCount());
            case SOLVED -> {
                if (VaultRoom.atExit(player)) {
                    leave(player);
                }
            }
            case READY, RECORDED -> { }
        }
    }

    private void capture(ServerPlayer player, Session session) {
        boolean blue = VaultRoom.onPlate(player, VaultRoom.BLUE_PLATE);
        session.room().setSignals(blue, false);
        Vec3 position = player.position();
        RelayTimeline timeline = session.timeline();
        timeline.capture(new RelayTimeline.Frame(position.x, position.y, position.z, blue));
        int remaining = timeline.remainingRecordingTicks();
        if (remaining == 0) {
            session.room().setSignals(false, false);
            move(player, session.room().level(), VaultRoom.ENTRY, 180, 0);
            action(player, "Echo saved  •  Press the gold console", ChatFormatting.GOLD);
        } else if (remaining % 20 == 0) {
            action(player, "REC  •  " + remaining / 20 + "s  •  Hold blue", ChatFormatting.AQUA);
        }
    }

    private void advance(ServerPlayer player, Session session, int tick) {
        boolean gold = VaultRoom.onPlate(player, VaultRoom.GOLD_PLATE);
        RelayTimeline.Playback frame = session.timeline().advance(gold);
        session.room().setSignals(frame.frame().onBlue(), gold);
        if ((tick & 1) == 0) {
            session.room().showEcho(frame.frame(), frame.overlapTicks() > 0);
        }
        if (frame.unlocked()) {
            session.room().openGate();
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.0f);
            action(player, "SYNC COMPLETE  •  Gate unlocked. Step onto the exit light.", ChatFormatting.GREEN);
        } else if (session.timeline().phase() == RelayTimeline.Phase.RECORDED) {
            session.room().setSignals(false, false);
            action(player, "Echo expired  •  Replay or record a new route", ChatFormatting.GOLD);
        }
    }

    private void release() {
        active.room().reset();
        active = null;
    }

    private static Arrival spawn(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        var spawn = overworld.getRespawnData();
        return new Arrival(overworld, Vec3.atBottomCenterOf(spawn.pos()), spawn.yaw(), spawn.pitch());
    }

    private static boolean move(ServerPlayer player, ServerLevel level, Vec3 destination, float yaw, float pitch) {
        boolean moved = player.teleportTo(level, destination.x, destination.y, destination.z, Set.of(), yaw, pitch, true);
        if (moved) {
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
        }
        return moved;
    }

    private static int instruction(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message));
        return 0;
    }

    private static void action(ServerPlayer player, String message, ChatFormatting color) {
        player.sendSystemMessage(Component.literal(message).withStyle(color), true);
    }

    private record Arrival(ServerLevel level, Vec3 position, float yaw, float pitch) {}

    private final class VaultKey extends Item {
        private VaultKey(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer serverPlayer) {
                // The same entry and exit rules apply through the key and the commands.
                int result = level.dimension().equals(VAULT) ? leave(serverPlayer) : enter(serverPlayer);
                return result == 1 ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            }
            return InteractionResult.SUCCESS;
        }
    }

    private record Session(UUID owner, Arrival original, VaultRoom room, RelayTimeline timeline) {
        boolean contains(ServerPlayer player) {
            return player.getUUID().equals(owner) && player.level() == room.level();
        }
    }
}
