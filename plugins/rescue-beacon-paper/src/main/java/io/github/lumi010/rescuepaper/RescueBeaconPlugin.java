package io.github.lumi010.rescuepaper;

import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class RescueBeaconPlugin extends JavaPlugin implements Listener {
    private static final int WARMUP_TICKS = 60;
    private static final int COOLDOWN_TICKS = 200;

    private final Map<UUID, BukkitTask> pending = new HashMap<>();
    private final Map<UUID, BukkitTask> cooldowns = new HashMap<>();
    private BeaconStore store;

    @Override
    public void onEnable() {
        try {
            store = new BeaconStore(getDataFolder().toPath().resolve("bindings.yml"));
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException failure) {
            getLogger().log(Level.SEVERE, "Could not load beacon bindings", failure);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        pending.values().forEach(BukkitTask::cancel);
        cooldowns.values().forEach(BukkitTask::cancel);
        pending.clear();
        cooldowns.clear();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onCompassUse(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || event.getMaterial() != Material.COMPASS
                || !player.isSneaking() || !canRecall(player)) {
            return;
        }

        Block clicked = event.getClickedBlock();
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked != null
                && clicked.getType() == Material.BEACON
                && event.useInteractedBlock() != org.bukkit.event.Event.Result.DENY
                && event.useItemInHand() != org.bukkit.event.Event.Result.DENY) {
            event.setCancelled(true);
            bind(player, clicked);
        } else if (event.getAction() == Action.RIGHT_CLICK_AIR) {
            event.setCancelled(true);
            startRecall(player);
        }
    }

    private void bind(Player player, Block beacon) {
        var binding = new BeaconStore.Binding(beacon.getWorld().getUID(), beacon.getX(), beacon.getY(), beacon.getZ());
        try {
            store.bind(player.getUniqueId(), binding);
            cancelRecall(player);
            tell(player, "Rescue beacon bound.");
        } catch (IOException failure) {
            getLogger().log(Level.WARNING, "Could not save the beacon binding", failure);
            tell(player, "Could not save your beacon.");
        }
    }

    private void startRecall(Player player) {
        if (!canRecall(player)) {
            return;
        }
        UUID id = player.getUniqueId();
        if (pending.containsKey(id)) {
            tell(player, "Recall already in progress.");
        } else if (cooldowns.containsKey(id)) {
            tell(player, "Recall is cooling down.");
        } else if (destination(player) != null) {
            pending.put(id, getServer().getScheduler().runTaskLater(this, () -> finishRecall(player), WARMUP_TICKS));
            tell(player, "Recalling in 3 seconds. Damage cancels the recall.");
        }
    }

    private void finishRecall(Player player) {
        UUID id = player.getUniqueId();
        pending.remove(id);
        if (!player.isOnline() || player.isDead() || !canRecall(player)) {
            return;
        }
        Location landing = destination(player);
        if (landing != null && player.teleport(landing, PlayerTeleportEvent.TeleportCause.PLUGIN)) {
            player.setFallDistance(0);
            cooldowns.put(id, getServer().getScheduler().runTaskLater(this, () -> cooldowns.remove(id), COOLDOWN_TICKS));
            tell(player, "Returned to your rescue beacon.");
        }
    }

    private Location destination(Player player) {
        var world = player.getWorld();
        var binding = store.get(player.getUniqueId());
        if (binding == null) {
            tell(player, "Sneak and right-click a beacon with a compass to bind it.");
            return null;
        }
        if (!world.getUID().equals(binding.world())) {
            tell(player, "Your rescue beacon is in another world.");
            return null;
        }
        // Check height and border before reading blocks or loading the beacon chunk.
        int y = binding.y();
        var landing = new Location(world, binding.x() + 0.5, y + 1, binding.z() + 0.5,
                player.getYaw(), player.getPitch());
        if (y < world.getMinHeight() || y > world.getMaxHeight() - 3 || !world.getWorldBorder().isInside(landing)
                || world.getBlockAt(binding.x(), y, binding.z()).getType() != Material.BEACON
                || !world.getBlockAt(binding.x(), y + 1, binding.z()).getType().isAir()
                || !world.getBlockAt(binding.x(), y + 2, binding.z()).getType().isAir()) {
            tell(player, "Your rescue beacon is missing or obstructed.");
            return null;
        }
        return landing;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getFinalDamage() > 0 && cancelRecall(player)) {
            tell(player, "Recall interrupted by damage.");
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        cancelRecall(event.getEntity());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        cancelRecall(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cancelRecall(event.getPlayer());
    }

    private boolean cancelRecall(Player player) {
        BukkitTask task = pending.remove(player.getUniqueId());
        if (task == null) {
            return false;
        }
        task.cancel();
        return true;
    }

    private static boolean canRecall(Player player) {
        return player.hasPermission("rescuebeacon.use") && player.getGameMode() != GameMode.SPECTATOR;
    }

    private static void tell(Player player, String message) {
        player.sendActionBar(Component.text(message));
    }
}
