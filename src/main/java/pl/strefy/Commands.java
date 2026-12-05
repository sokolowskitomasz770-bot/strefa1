package pl.strefy;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class Commands implements CommandExecutor, TabCompleter {
    private final StrefyPlugin plugin;

    public Commands(StrefyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Tylko dla graczy.");
            return true;
        }
        if (!p.hasPermission("nemostrefy.admin")) {
            plugin.msg(p, "<red>Brak uprawnień.");
            return true;
        }
        if (args.length == 0) {
            plugin.menus().openList(p);
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "wand" -> {
                p.getInventory().addItem(plugin.wands().wand());
                plugin.msg(p, "Otrzymano różdżkę. LPM = punkt 1, PPM = punkt 2, potem <white>/astrefy create <nazwa>");
            }
            case "create" -> {
                if (args.length < 2) {
                    plugin.msg(p, "Użycie: <white>/astrefy create <nazwa>");
                    return true;
                }
                create(p, args[1]);
            }
            case "clear" -> {
                if (args.length < 2) {
                    plugin.msg(p, "Użycie: <white>/astrefy clear <nazwa>");
                    return true;
                }
                Zone z = plugin.zones().get(args[1]);
                if (z == null) {
                    plugin.msg(p, "<red>Nie ma takiej strefy.");
                    return true;
                }
                int n = plugin.zones().clear(z);
                plugin.zones().savePlaced(false);
                plugin.msg(p, "Usunięto <white>" + n + "<gray> postawionych bloków ze strefy <white>" + z.name + "<gray>.");
            }
            default -> plugin.msg(p, "Użycie: <white>/astrefy [wand|create <nazwa>|clear <nazwa>]");
        }
        return true;
    }

    private void create(Player p, String name) {
        if (!name.matches("[A-Za-z0-9_-]{1,24}")) {
            plugin.msg(p, "<red>Nazwa może mieć 1-24 znaków: litery, cyfry, _ i -.");
            return;
        }
        if (plugin.zones().get(name) != null) {
            plugin.msg(p, "<red>Strefa o takiej nazwie już istnieje.");
            return;
        }
        Location[] sel = plugin.wands().selection(p.getUniqueId());
        if (sel == null || sel[0] == null || sel[1] == null) {
            plugin.msg(p, "<red>Najpierw zaznacz dwa punkty różdżką (<white>/astrefy wand<red>).");
            return;
        }
        if (sel[0].getWorld() == null || !sel[0].getWorld().equals(sel[1].getWorld())) {
            plugin.msg(p, "<red>Punkty muszą być w tym samym świecie.");
            return;
        }

        Zone z = new Zone(name);
        z.world = sel[0].getWorld().getName();
        z.minX = Math.min(sel[0].getBlockX(), sel[1].getBlockX());
        z.minY = Math.min(sel[0].getBlockY(), sel[1].getBlockY());
        z.minZ = Math.min(sel[0].getBlockZ(), sel[1].getBlockZ());
        z.maxX = Math.max(sel[0].getBlockX(), sel[1].getBlockX());
        z.maxY = Math.max(sel[0].getBlockY(), sel[1].getBlockY());
        z.maxZ = Math.max(sel[0].getBlockZ(), sel[1].getBlockZ());

        plugin.zones().add(z);
        plugin.msg(p, "Utworzono strefę <white>" + name + "<gray> (" + z.volume() + " bloków). Od teraz mapa w niej jest chroniona.");
        plugin.menus().openEdit(p, z);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : List.of("wand", "create", "clear")) {
                if (s.startsWith(args[0].toLowerCase())) out.add(s);
            }
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("clear")) {
            for (Zone z : plugin.zones().all()) {
                if (z.name.toLowerCase().startsWith(args[1].toLowerCase())) out.add(z.name);
            }
        }
        return out;
    }
}
