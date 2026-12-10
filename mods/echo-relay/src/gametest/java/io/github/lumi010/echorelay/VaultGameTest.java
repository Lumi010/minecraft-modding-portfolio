package io.github.lumi010.echorelay;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public final class VaultGameTest implements FabricClientGameTest {
    private static final BlockPos GATE = new BlockPos(0, 73, -5);

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(settings -> settings.setName("Echo Relay Demo")).create()) {
            TestServerContext server = world.getServer();
            useVaultKey(server);
            context.waitTicks(10);
            world.getClientWorld().waitForChunksRender();
            assertGate(server, false);
            context.takeScreenshot("echo-relay-vault");

            useConsole(server, VaultRoom.RECORD_BUTTON);
            context.waitTicks(25);
            standOn(server, VaultRoom.BLUE_PLATE);
            context.waitTicks(RelayTimeline.RECORDING_TICKS);

            useConsole(server, VaultRoom.PLAY_BUTTON);
            server.runOnServer(instance -> {
                var player = instance.getPlayerList().getPlayers().getFirst();
                player.teleportTo(player.level(), 0.5, 72, 5.5, Set.of(), 138, 6, true);
            });
            context.waitTicks(65);
            context.takeScreenshot("echo-relay-replay");
            context.waitTicks(RelayTimeline.RECORDING_TICKS - 55);
            assertGate(server, false);

            useConsole(server, VaultRoom.PLAY_BUTTON);
            standOn(server, VaultRoom.GOLD_PLATE);
            context.waitTicks(70);
            assertGate(server, true);
            context.takeScreenshot("echo-relay-gate-open");

            server.runCommand("execute as @a at @s run echorelay reset");
            context.waitTicks(5);
            assertGate(server, false);
            useVaultKey(server);
            context.waitTicks(10);
            server.runOnServer(instance -> {
                var player = instance.getPlayerList().getPlayers().getFirst();
                verify(player.level().dimension().equals(Level.OVERWORLD), "Exit must return to the Overworld");
                BlockPos chestPos = player.blockPosition().offset(2, 0, 0);
                player.level().setBlock(chestPos, Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
                if (player.level().getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                    chest.setItem(13, new ItemStack(BuiltInRegistries.ITEM.getValue(EchoRelay.VAULT_KEY_ID)));
                } else {
                    throw new AssertionError("Demo chest was not created");
                }
            });
        }
    }

    private static void useVaultKey(TestServerContext server) {
        server.runOnServer(instance -> {
            var player = instance.getPlayerList().getPlayers().getFirst();
            var key = BuiltInRegistries.ITEM.getValue(EchoRelay.VAULT_KEY_ID);
            verify(key.use(player.level(), player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                    "Using the key must move the player between worlds");
        });
    }

    private static void useConsole(TestServerContext server, BlockPos button) {
        server.runOnServer(instance -> {
            var player = instance.getPlayerList().getPlayers().getFirst();
            var hit = new BlockHitResult(Vec3.atCenterOf(button), Direction.UP, button, false);
            var result = UseBlockCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, hit);
            verify(result == InteractionResult.SUCCESS, "Vault console must respond");
        });
    }

    private static void standOn(TestServerContext server, BlockPos plate) {
        server.runOnServer(instance -> {
            var player = instance.getPlayerList().getPlayers().getFirst();
            player.teleportTo(player.level(), plate.getX() + 0.5, plate.getY() + 0.15, plate.getZ() + 0.5,
                    Set.of(), 90, 0, true);
        });
    }

    private static void assertGate(TestServerContext server, boolean open) {
        server.runOnServer(instance -> {
            var player = instance.getPlayerList().getPlayers().getFirst();
            verify(player.level().dimension().equals(EchoRelay.VAULT), "Player must be inside the demo vault");
            verify(player.level().getBlockState(GATE).is(open ? Blocks.AIR : Blocks.TINTED_GLASS),
                    open ? "Paired plates should open the gate" : "Gate should be closed");
        });
    }

    private static void verify(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
