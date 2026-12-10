package io.github.lumi010.signalsprint;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class SignalSprint extends JavaPlugin implements Listener {
    private static final int MAX_CHECKPOINTS = 12;
    private final List<Location> checkpoints = new ArrayList<>();
    private final Map<UUID, SprintRun> runs = new HashMap<>();
    private final Map<UUID, Long> bestTimes = new HashMap<>();
    private Location start;
    private Location finish;

    @Override
    public void onEnable() {
        start = getConfig().getLocation("start");
        finish = getConfig().getLocation("finish");
        for (Object value : getConfig().getList("checkpoints", List.of())) {
            if (value instanceof Location location) {
                checkpoints.add(location);
            }
        }
        var command = Objects.requireNonNull(getCommand("signalsprint"));
        command.setTabCompleter((sender, ignored, alias, args) -> {
            if (args.length != 1) {
                return List.of();
            }
            var words = new ArrayList<>(List.of("join", "leave", "status", "help"));
            if (sender.hasPermission("signalsprint.setup")) {
                words.addAll(List.of("setstart", "add", "setfinish", "clear"));
            }
            return words.stream().filter(word -> word.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        });
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Use this command in game.");
            return true;
        }
        String action = args.length == 1 ? args[0].toLowerCase(Locale.ROOT) : "help";
        switch (action) {
            case "join" -> join(player);
            case "leave" -> {
                runs.remove(player.getUniqueId());
                player.sendMessage("Left the sprint.");
            }
            case "status" -> status(player);
            case "setstart", "add", "setfinish", "clear" -> editCourse(player, action);
            default -> player.sendMessage("/sprint join, leave or status"
                    + (player.hasPermission("signalsprint.setup") ? " | Setup: setstart, add, setfinish, clear" : ""));
        }
        return true;
    }

    private void editCourse(Player player, String action) {
        if (!player.hasPermission("signalsprint.setup")) {
            player.sendMessage("Course setup requires signalsprint.setup.");
            return;
        }
        Location point = player.getLocation().toBlockLocation();
        if (action.equals("clear")) {
            start = null;
            finish = null;
            checkpoints.clear();
        } else if (action.equals("setstart") && start == null) {
            start = point;
        } else {
            if (start == null || !Objects.equals(start.getWorld(), point.getWorld())) {
                player.sendMessage("Set the start first and keep the course in one world.");
                return;
            }
            if (sameBlock(point, start) || sameBlock(point, finish)
                    || checkpoints.stream().anyMatch(checkpoint -> sameBlock(point, checkpoint))) {
                player.sendMessage("Choose an unused block for that course point.");
                return;
            }
            switch (action) {
                case "setstart" -> start = point;
                case "setfinish" -> finish = point;
                case "add" -> {
                    if (checkpoints.size() == MAX_CHECKPOINTS) {
                        player.sendMessage("The course already has twelve checkpoints.");
                        return;
                    }
                    checkpoints.add(point);
                }
                default -> throw new IllegalArgumentException(action);
            }
        }
        runs.clear();
        bestTimes.clear();
        getConfig().set("start", start);
        getConfig().set("checkpoints", checkpoints);
        getConfig().set("finish", finish);
        saveConfig();
        player.sendMessage("Course saved. Active runs and session best times were reset.");
    }

    private void join(Player player) {
        if (start == null || finish == null || checkpoints.isEmpty()) {
            player.sendMessage("The course needs a start, a checkpoint and a finish.");
            return;
        }
        runs.put(player.getUniqueId(), new SprintRun(checkpoints.size() + 2));
        player.sendMessage("Sprint ready. Step onto the start block at " + coordinates(start) + ".");
    }

    private void status(Player player) {
        var run = runs.get(player.getUniqueId());
        if (run == null) {
            Long best = bestTimes.get(player.getUniqueId());
            player.sendMessage(best == null ? "Use /sprint join to start a run." : "Session best: " + seconds(best));
            return;
        }
        player.sendMessage("Next course point: " + coordinates(pointAt(run.next())));
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event instanceof PlayerTeleportEvent || !event.hasChangedBlock()) {
            return;
        }
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        SprintRun run = runs.get(id);
        if (run == null || !sameBlock(event.getTo(), pointAt(run.next()))) {
            return;
        }
        long now = System.nanoTime();
        SprintRun.Result result = run.arrive(run.next(), now);
        switch (result) {
            case STARTED -> {
                feedback(player, "Go! Checkpoint 1: " + coordinates(pointAt(run.next())), 1.25f);
            }
            case CHECKPOINT -> feedback(player, seconds(run.elapsed(now)) + " | Next: " + coordinates(pointAt(run.next())), 1.5f);
            case FINISHED -> {
                runs.remove(id);
                long time = run.elapsed(now);
                long best = bestTimes.merge(id, time, Math::min);
                feedback(player, "Finished " + seconds(time) + " | Best " + seconds(best), 2f);
                player.sendMessage("Finish time: " + seconds(time) + " | Session best: " + seconds(best));
            }
            case IGNORED -> { }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        runs.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!sameBlock(event.getFrom(), event.getTo())) {
            runs.remove(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        runs.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        runs.remove(event.getEntity().getUniqueId());
    }

    private Location pointAt(int index) {
        if (index == 0) {
            return start;
        }
        return index == checkpoints.size() + 1 ? finish : checkpoints.get(index - 1);
    }

    private static boolean sameBlock(Location first, Location second) {
        return first != null && second != null && Objects.equals(first.getWorld(), second.getWorld())
                && first.getBlockX() == second.getBlockX()
                && first.getBlockY() == second.getBlockY()
                && first.getBlockZ() == second.getBlockZ();
    }

    private static String coordinates(Location point) {
        return point.getBlockX() + ", " + point.getBlockY() + ", " + point.getBlockZ();
    }

    private static String seconds(long nanos) {
        return String.format(Locale.ROOT, "%.2fs", nanos / 1_000_000_000.0);
    }

    private static void feedback(Player player, String message, float pitch) {
        player.sendActionBar(Component.text(message, NamedTextColor.AQUA));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, pitch);
    }
}
