package io.github.lumi010.rescuepaper;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RescueBeaconTest {
    private ServerMock server;
    private PlayerMock player;
    private Block beacon;
    private Location start;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        MockBukkit.load(RescueBeaconPlugin.class);
        var world = server.addSimpleWorld("vault");
        player = server.addPlayer();
        start = new Location(world, 12.5, 70, 0.5);
        player.teleport(start);
        player.setSneaking(true);
        beacon = world.getBlockAt(0, 69, 0);
        beacon.setType(Material.BEACON);
        beacon.getRelative(BlockFace.UP).setType(Material.AIR);
        beacon.getRelative(BlockFace.UP, 2).setType(Material.AIR);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void compassRecallsAfterWarmup() {
        interact(Action.RIGHT_CLICK_BLOCK, beacon);
        interact(Action.RIGHT_CLICK_AIR, null);
        server.getScheduler().performTicks(59);
        assertEquals(start, player.getLocation());
        server.getScheduler().performTicks(2);
        assertEquals(new Location(start.getWorld(), 0.5, 70, 0.5), player.getLocation());
    }

    @Test
    void obstructionDuringWarmupPreventsTeleport() {
        interact(Action.RIGHT_CLICK_BLOCK, beacon);
        interact(Action.RIGHT_CLICK_AIR, null);
        beacon.getRelative(BlockFace.UP).setType(Material.STONE);
        server.getScheduler().performTicks(61);
        assertEquals(start, player.getLocation());
    }

    @Test
    void bindingsSurviveStoreReload(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("bindings.yml");
        var owner = UUID.randomUUID();
        var otherPlayer = UUID.randomUUID();
        var world = UUID.randomUUID();
        var original = new BeaconStore(file);
        original.bind(owner, new BeaconStore.Binding(world, -20, 65, 7));
        original.bind(otherPlayer, new BeaconStore.Binding(world, 15, 70, 0));
        original.bind(owner, new BeaconStore.Binding(world, -21, 65, 8));

        var reloaded = new BeaconStore(file);
        assertEquals(new BeaconStore.Binding(world, -21, 65, 8), reloaded.get(owner));
        assertEquals(new BeaconStore.Binding(world, 15, 70, 0), reloaded.get(otherPlayer));
    }

    private void interact(Action action, Block block) {
        var event = new PlayerInteractEvent(player, action, new ItemStack(Material.COMPASS),
                block, BlockFace.UP, EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);
    }
}
