package pl.strefy;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;

public class StrefyPlugin extends JavaPlugin {
    private ZoneManager zones;
    private WandListener wands;
    private Menus menus;
    private NamespacedKey wandKey;
    private Object genManager;
    private Method genFind;
    private boolean genFailed;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        wandKey = new NamespacedKey(this, "wand");
        zones = new ZoneManager(this);
        zones.load();
        wands = new WandListener(this);
        menus = new Menus(this);

        Bukkit.getPluginManager().registerEvents(wands, this);
        Bukkit.getPluginManager().registerEvents(menus, this);
        Bukkit.getPluginManager().registerEvents(new ProtectListener(this), this);

        Commands cmds = new Commands(this);
        getCommand("astrefy").setExecutor(cmds);
        getCommand("astrefy").setTabCompleter(cmds);

        zones.start();
    }

    @Override
    public void onDisable() {
        if (zones != null) {
            zones.saveZones();
            zones.savePlaced(true);
        }
    }

    public void msg(CommandSender to, String text) {
        to.sendMessage(MiniMessage.miniMessage().deserialize("<dark_gray>[<aqua>Strefy</aqua>]</dark_gray> <gray>" + text));
    }

    /** Czy blok leży w generatorze z pluginu NemoGeneratory (jeśli jest zainstalowany). */
    public boolean inGenerator(Block b) {
        if (genFailed) return false;
        if (genManager == null) {
            Plugin g = getServer().getPluginManager().getPlugin("NemoGeneratory");
            if (g == null || !g.isEnabled()) return false;
            try {
                Object mgr = g.getClass().getMethod("gens").invoke(g);
                genFind = mgr.getClass().getMethod("find", Location.class);
                genManager = mgr;
            } catch (ReflectiveOperationException ex) {
                genFailed = true;
                getLogger().warning("Nie udało się połączyć z NemoGeneratory: " + ex.getMessage());
                return false;
            }
        }
        try {
            return genFind.invoke(genManager, b.getLocation()) != null;
        } catch (ReflectiveOperationException ex) {
            return false;
        }
    }

    /** Strefa w danym bloku - z pominięciem obszarów generatorów (tam rządzi NemoGeneratory). */
    public Zone zoneAt(Block b) {
        Zone z = zones.find(b);
        if (z == null) return null;
        return inGenerator(b) ? null : z;
    }

    public ZoneManager zones() { return zones; }
    public WandListener wands() { return wands; }
    public Menus menus() { return menus; }
    public NamespacedKey wandKey() { return wandKey; }
}
