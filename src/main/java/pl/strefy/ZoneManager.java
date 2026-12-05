package pl.strefy;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;

public class ZoneManager {
    private final StrefyPlugin plugin;
    private final File zonesFile;
    private final File placedFile;
    private final Map<String, Zone> zones = new LinkedHashMap<>();

    public ZoneManager(StrefyPlugin plugin) {
        this.plugin = plugin;
        this.zonesFile = new File(plugin.getDataFolder(), "zones.yml");
        this.placedFile = new File(plugin.getDataFolder(), "placed.yml");
    }

    public Collection<Zone> all() {
        return zones.values();
    }

    public Zone get(String name) {
        return zones.get(name.toLowerCase());
    }

    public void add(Zone z) {
        zones.put(z.name.toLowerCase(), z);
        saveZones();
    }

    public void delete(Zone z) {
        zones.remove(z.name.toLowerCase());
        saveZones();
        savePlaced(false);
    }

    public Zone find(Block b) {
        for (Zone z : zones.values()) {
            if (z.contains(b)) return z;
        }
        return null;
    }

    // ---------- wczytywanie / zapis ----------

    public void load() {
        zones.clear();
        if (zonesFile.exists()) {
            YamlConfiguration c = YamlConfiguration.loadConfiguration(zonesFile);
            ConfigurationSection root = c.getConfigurationSection("zones");
            if (root != null) {
                for (String key : root.getKeys(false)) {
                    ConfigurationSection s = root.getConfigurationSection(key);
                    if (s == null) continue;
                    Zone z = new Zone(key);
                    z.world = s.getString("world");
                    z.minX = s.getInt("minX");
                    z.minY = s.getInt("minY");
                    z.minZ = s.getInt("minZ");
                    z.maxX = s.getInt("maxX");
                    z.maxY = s.getInt("maxY");
                    z.maxZ = s.getInt("maxZ");
                    z.allowPlace = s.getBoolean("allowPlace", true);
                    z.ownOnly = s.getBoolean("ownOnly", false);
                    z.lifetime = Math.max(0, s.getInt("lifetime", 0));
                    z.drops = s.getBoolean("drops", true);
                    z.autoClear = Math.max(0, s.getInt("autoClear", 0));
                    zones.put(key.toLowerCase(), z);
                }
            }
        }
        if (placedFile.exists()) {
            YamlConfiguration c = YamlConfiguration.loadConfiguration(placedFile);
            for (String key : c.getKeys(false)) {
                Zone z = zones.get(key.toLowerCase());
                if (z == null) continue;
                for (String line : c.getStringList(key)) {
                    try {
                        String[] p = line.split(",");
                        BlockPos pos = new BlockPos(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
                        z.placed.put(pos, new Placed(UUID.fromString(p[3]), Long.parseLong(p[4])));
                    } catch (RuntimeException ignored) {
                        // uszkodzony wpis - pomijamy
                    }
                }
            }
        }
    }

    public void saveZones() {
        YamlConfiguration c = new YamlConfiguration();
        for (Zone z : zones.values()) {
            String p = "zones." + z.name + ".";
            c.set(p + "world", z.world);
            c.set(p + "minX", z.minX);
            c.set(p + "minY", z.minY);
            c.set(p + "minZ", z.minZ);
            c.set(p + "maxX", z.maxX);
            c.set(p + "maxY", z.maxY);
            c.set(p + "maxZ", z.maxZ);
            c.set(p + "allowPlace", z.allowPlace);
            c.set(p + "ownOnly", z.ownOnly);
            c.set(p + "lifetime", z.lifetime);
            c.set(p + "drops", z.drops);
            c.set(p + "autoClear", z.autoClear);
        }
        try {
            plugin.getDataFolder().mkdirs();
            c.save(zonesFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Nie udało się zapisać zones.yml: " + ex.getMessage());
        }
    }

    public void savePlaced(boolean sync) {
        YamlConfiguration c = new YamlConfiguration();
        for (Zone z : zones.values()) {
            if (z.placed.isEmpty()) continue;
            List<String> lines = new ArrayList<>(z.placed.size());
            for (Map.Entry<BlockPos, Placed> e : z.placed.entrySet()) {
                BlockPos b = e.getKey();
                lines.add(b.x() + "," + b.y() + "," + b.z() + "," + e.getValue().owner() + "," + e.getValue().time());
            }
            c.set(z.name, lines);
        }
        String data = c.saveToString();
        if (sync) {
            write(data);
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(data));
        }
    }

    private synchronized void write(String data) {
        try {
            plugin.getDataFolder().mkdirs();
            File tmp = new File(plugin.getDataFolder(), "placed.yml.tmp");
            Files.writeString(tmp.toPath(), data, StandardCharsets.UTF_8);
            Files.move(tmp.toPath(), placedFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            plugin.getLogger().warning("Nie udało się zapisać placed.yml: " + ex.getMessage());
        }
    }

    // ---------- zadania ----------

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickLifetime, 20L, 20L);
        long period = Math.max(1, plugin.getConfig().getInt("autosave-minutes", 5)) * 60L * 20L;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> savePlaced(false), period, period);
    }

    /** Usuwa postawione bloki, którym minął czas życia. */
    private void tickLifetime() {
        long now = System.currentTimeMillis();
        for (Zone z : zones.values()) {
            if (z.autoClear > 0) {
                if (z.nextClear == 0) {
                    z.nextClear = now + z.autoClear * 60_000L;
                } else if (now >= z.nextClear) {
                    z.nextClear = now + z.autoClear * 60_000L;
                    if (!z.placed.isEmpty()) clear(z);
                }
            }
            if (z.lifetime <= 0 || z.placed.isEmpty()) continue;
            World w = Bukkit.getWorld(z.world);
            if (w == null) continue;
            long limit = now - z.lifetime * 1000L;
            int removed = 0;
            Iterator<Map.Entry<BlockPos, Placed>> it = z.placed.entrySet().iterator();
            while (it.hasNext() && removed < 2000) {
                Map.Entry<BlockPos, Placed> e = it.next();
                if (e.getValue().time() > limit) continue;
                BlockPos b = e.getKey();
                if (!w.isChunkLoaded(b.x() >> 4, b.z() >> 4)) continue;
                w.getBlockAt(b.x(), b.y(), b.z()).setType(Material.AIR, false);
                it.remove();
                removed++;
            }
        }
    }

    /** Natychmiast usuwa wszystkie postawione przez graczy bloki w strefie. Zwraca ich liczbę. */
    public int clear(Zone z) {
        World w = Bukkit.getWorld(z.world);
        int count = z.placed.size();
        if (w != null) {
            for (BlockPos b : z.placed.keySet()) {
                w.getBlockAt(b.x(), b.y(), b.z()).setType(Material.AIR, false);
            }
        }
        z.placed.clear();
        return count;
    }
}
