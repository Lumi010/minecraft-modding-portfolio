package io.github.lumi010.rescuepaper;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

final class BeaconStore {
    record Binding(UUID world, int x, int y, int z) {}

    private final Path file;
    private YamlConfiguration data;

    BeaconStore(Path file) throws IOException, InvalidConfigurationException {
        this.file = file;
        data = new YamlConfiguration();
        if (Files.exists(file)) {
            data.load(file.toFile());
        }
    }

    Binding get(UUID player) {
        var entry = data.getConfigurationSection(player.toString());
        if (entry == null || !entry.isInt("x") || !entry.isInt("y") || !entry.isInt("z")) {
            return null;
        }
        try {
            return new Binding(UUID.fromString(entry.getString("world", "")),
                    entry.getInt("x"), entry.getInt("y"), entry.getInt("z"));
        } catch (IllegalArgumentException invalidWorld) {
            return null;
        }
    }

    void bind(UUID player, Binding binding) throws IOException {
        // Update memory only after the replacement is on disk.
        var updated = new YamlConfiguration();
        try {
            updated.loadFromString(data.saveToString());
        } catch (InvalidConfigurationException impossible) {
            throw new IOException("Could not copy the binding data", impossible);
        }
        String key = player.toString();
        updated.set(key + ".world", binding.world().toString());
        updated.set(key + ".x", binding.x());
        updated.set(key + ".y", binding.y());
        updated.set(key + ".z", binding.z());

        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        updated.save(temporary.toFile());
        Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        data = updated;
    }
}
