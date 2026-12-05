package pl.strefy;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WandListener implements Listener {
    private final StrefyPlugin plugin;
    private final Map<UUID, Location[]> selections = new HashMap<>();

    public WandListener(StrefyPlugin plugin) {
        this.plugin = plugin;
    }

    public Location[] selection(UUID id) {
        return selections.get(id);
    }

    public ItemStack wand() {
        ItemStack item = Menus.item(Material.BREEZE_ROD, "<gold>Różdżka stref",
                "<gray>LPM: ustaw punkt 1", "<gray>PPM: ustaw punkt 2");
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(plugin.wandKey(), PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Action a = e.getAction();
        if (a != Action.LEFT_CLICK_BLOCK && a != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = e.getItem();
        if (it == null || !it.hasItemMeta()) return;
        if (!it.getItemMeta().getPersistentDataContainer().has(plugin.wandKey(), PersistentDataType.BYTE)) return;
        Player p = e.getPlayer();
        if (!p.hasPermission("nemostrefy.admin")) return;
        e.setCancelled(true);
        Location[] sel = selections.computeIfAbsent(p.getUniqueId(), k -> new Location[2]);
        int idx = a == Action.LEFT_CLICK_BLOCK ? 0 : 1;
        Location l = e.getClickedBlock().getLocation();
        sel[idx] = l;
        plugin.msg(p, "Punkt " + (idx + 1) + " ustawiony: <white>" + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ());
    }
}
