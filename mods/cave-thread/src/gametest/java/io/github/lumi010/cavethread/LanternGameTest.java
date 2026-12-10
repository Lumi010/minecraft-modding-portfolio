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
                player.setShiftKeyDown(true);
                check(lantern.use(player.level(), player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS,
                        "a pulse should reveal the current trail");
            });
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
