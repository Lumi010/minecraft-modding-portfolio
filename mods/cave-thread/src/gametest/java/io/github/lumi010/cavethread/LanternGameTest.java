package io.github.lumi010.cavethread;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

public final class LanternGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (var world = context.worldBuilder().create()) {
            var server = world.getServer();
            server.runOnServer(instance -> {
                var commands = instance.getCommands();
                var source = instance.createCommandSourceStack();
                commands.performPrefixedCommand(source, "forceload add -16 -16 16 16");
                commands.performPrefixedCommand(source, "fill -5 198 -3 5 205 25 deepslate");
                commands.performPrefixedCommand(source, "fill -3 199 -2 3 203 24 air");
                commands.performPrefixedCommand(source, "fill -2 198 -2 2 198 24 deepslate_tiles");
                commands.performPrefixedCommand(source, "setblock -2 199 5 lantern");
                commands.performPrefixedCommand(source, "setblock 2 199 10 soul_lantern");
                commands.performPrefixedCommand(source, "setblock -2 199 15 lantern");
                commands.performPrefixedCommand(source, "tp @a 0.5 199 11.5 0 0");
            });
            context.waitTicks(25);
            server.runOnServer(instance -> {
                var player = instance.getPlayerList().getPlayers().getFirst();
                var lantern = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("cavethread", "thread_lantern"));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(lantern));
                check(lantern.use(player.level(), player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                        "mark should succeed");
            });
            context.waitTicks(15);
            server.runOnServer(instance -> {
                var player = instance.getPlayerList().getPlayers().getFirst();
                var lantern = player.getMainHandItem().getItem();
                check(lantern.use(player.level(), player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL,
                        "a mark at the same point must be rejected");
                instance.getCommands().performPrefixedCommand(instance.createCommandSourceStack(), "tp @a 0.5 199 6 0 0");
                check(lantern.use(player.level(), player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                        "a second mark should succeed");
                instance.getCommands().performPrefixedCommand(instance.createCommandSourceStack(), "tp @a 0.5 199 0 0 4");
            });
            context.waitTicks(14);
            server.runOnServer(instance -> {
                var player = instance.getPlayerList().getPlayers().getFirst();
                var lantern = player.getMainHandItem().getItem();
                player.setShiftKeyDown(true);
                check(lantern.use(player.level(), player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                        "a pulse should reveal the current trail");
            });
            context.waitTicks(3);
            context.takeScreenshot("cave-thread-lantern-pulse");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
