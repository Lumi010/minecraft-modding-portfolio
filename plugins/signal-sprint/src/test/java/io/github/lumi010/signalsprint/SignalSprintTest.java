package io.github.lumi010.signalsprint;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignalSprintTest {
    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void commandsSaveCourseAndMovementCompletesIt() {
        var server = MockBukkit.mock();
        var plugin = MockBukkit.load(SignalSprint.class);
        var world = server.addSimpleWorld("course");
        var player = server.addPlayer();
        player.setOp(true);
        var start = new Location(world, 0, 70, 0);
        var checkpoint = new Location(world, 4, 70, 0);
        var finish = new Location(world, 8, 70, 0);

        player.teleport(start);
        assertTrue(server.dispatchCommand(player, "sprint setstart"));
        player.teleport(checkpoint);
        assertTrue(server.dispatchCommand(player, "sprint add"));
        player.teleport(finish);
        assertTrue(server.dispatchCommand(player, "sprint setfinish"));
        plugin.reloadConfig();
        assertInstanceOf(Location.class, plugin.getConfig().get("start"));
        assertTrue(server.dispatchCommand(player, "sprint join"));

        server.getPluginManager().callEvent(new PlayerMoveEvent(player, finish, start));
        server.getPluginManager().callEvent(new PlayerMoveEvent(player, start, finish));
        server.getPluginManager().callEvent(new PlayerMoveEvent(player, finish, checkpoint));
        server.getPluginManager().callEvent(new PlayerMoveEvent(player, checkpoint, finish));

        boolean finished = false;
        for (Component message = player.nextComponentMessage(); message != null; message = player.nextComponentMessage()) {
            finished |= message.toString().contains("Finish time:");
        }
        assertTrue(finished, "an ordered run must produce a finish message");
    }
}
