package pl.strefy;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class Menus implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    enum Type { LIST, EDIT }

    static class Holder implements InventoryHolder {
        final Type type;
        final Zone zone;
        Inventory inv;

        Holder(Type type, Zone zone) {
            this.type = type;
            this.zone = zone;
        }

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    private final StrefyPlugin plugin;

    public Menus(StrefyPlugin plugin) {
        this.plugin = plugin;
    }

    static ItemStack item(Material m, String name, String... lore) {
        ItemStack i = new ItemStack(m);
        ItemMeta meta = i.getItemMeta();
        meta.displayName(MM.deserialize(name).decoration(TextDecoration.ITALIC, false));
        if (lore.length > 0) {
            List<Component> l = new ArrayList<>();
            for (String s : lore) l.add(MM.deserialize(s).decoration(TextDecoration.ITALIC, false));
            meta.lore(l);
        }
        i.setItemMeta(meta);
        return i;
    }

    private static ItemStack toggle(String name, String desc, boolean on) {
        return item(on ? Material.LIME_DYE : Material.GRAY_DYE,
                (on ? "<green>" : "<red>") + name,
                "<gray>" + desc,
                "",
                on ? "<green>Włączone" : "<red>Wyłączone",
                "<yellow>Kliknij, aby przełączyć");
    }

    public void openList(Player p) {
        Holder h = new Holder(Type.LIST, null);
        Inventory inv = Bukkit.createInventory(h, 54, MM.deserialize("<dark_gray>Strefy budowania"));
        h.inv = inv;
        int i = 0;
        for (Zone z : plugin.zones().all()) {
            if (i >= 45) break;
            inv.setItem(i++, item(Material.GRASS_BLOCK, "<aqua>" + z.name,
                    "<gray>Świat: <white>" + z.world,
                    "<gray>Rozmiar: <white>" + z.volume() + " bloków",
                    "<gray>Postawionych bloków: <white>" + z.placed.size(),
                    "",
                    "<yellow>Kliknij, aby edytować"));
        }
        p.openInventory(inv);
    }

    public void openEdit(Player p, Zone z) {
        Holder h = new Holder(Type.EDIT, z);
        Inventory inv = Bukkit.createInventory(h, 27, MM.deserialize("<dark_gray>Strefa: " + z.name));
        h.inv = inv;
        fillEdit(inv, z);
        inv.setItem(18, item(Material.ARROW, "<gray>Wróć"));
        inv.setItem(22, item(Material.TNT, "<red>Usuń strefę", "<gray>Shift + LPM, aby potwierdzić",
                "<gray>(bloki mapy zostają, kasuje się tylko ochrona)"));
        p.openInventory(inv);
    }

    private void fillEdit(Inventory inv, Zone z) {
        inv.setItem(10, toggle("Stawianie bloków", "Gracze mogą stawiać bloki w strefie", z.allowPlace));
        inv.setItem(11, item(Material.IRON_PICKAXE, "<yellow>Niszczenie bloków",
                "<gray>Tryb: <white>" + (z.ownOnly ? "tylko własne bloki" : "wszystkie postawione przez graczy"),
                "<gray>Oryginalna mapa jest zawsze chroniona",
                "",
                "<yellow>Kliknij, aby przełączyć"));
        inv.setItem(12, toggle("Drop z bloków", "Zniszczone bloki wypadają jako przedmioty", z.drops));
        inv.setItem(14, item(Material.CLOCK,
                "<yellow>Czas życia bloków: <white>" + (z.lifetime == 0 ? "bez limitu" : z.lifetime + "s"),
                "<gray>Postawione bloki znikają po tym czasie",
                "",
                "<green>LPM<gray>: +5s", "<green>PPM<gray>: -5s",
                "<green>Shift+LPM<gray>: +30s", "<green>Shift+PPM<gray>: -30s"));
        inv.setItem(15, item(Material.HOPPER,
                "<yellow>Auto-czyszczenie: <white>" + (z.autoClear == 0 ? "wyłączone" : "co " + z.autoClear + " min"),
                "<gray>Cyklicznie usuwa bloki postawione przez graczy",
                "<gray>(oryginalna mapa i generatory są nietknięte)",
                "",
                "<green>LPM<gray>: +1 min", "<green>PPM<gray>: -1 min",
                "<green>Shift+LPM<gray>: +10 min", "<green>Shift+PPM<gray>: -10 min"));
        inv.setItem(16, item(Material.EMERALD, "<green>Wyczyść postawione bloki",
                "<gray>Postawionych teraz: <white>" + z.placed.size(),
                "<gray>Usuwa wszystko, co zbudowali gracze",
                "",
                "<yellow>Shift + LPM, aby potwierdzić"));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (!p.hasPermission("nemostrefy.admin")) {
            p.closeInventory();
            return;
        }
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;

        int slot = e.getSlot();
        ClickType ct = e.getClick();

        if (h.type == Type.LIST) {
            List<Zone> list = new ArrayList<>(plugin.zones().all());
            if (slot >= 0 && slot < list.size() && slot < 45) openEdit(p, list.get(slot));
            return;
        }

        Zone z = h.zone;
        switch (slot) {
            case 10 -> {
                z.allowPlace = !z.allowPlace;
                save(h, z);
            }
            case 11 -> {
                z.ownOnly = !z.ownOnly;
                save(h, z);
            }
            case 12 -> {
                z.drops = !z.drops;
                save(h, z);
            }
            case 14 -> {
                int delta = switch (ct) {
                    case LEFT -> 5;
                    case RIGHT -> -5;
                    case SHIFT_LEFT -> 30;
                    case SHIFT_RIGHT -> -30;
                    default -> 0;
                };
                if (delta != 0) {
                    z.lifetime = Math.max(0, z.lifetime + delta);
                    save(h, z);
                }
            }
            case 15 -> {
                int delta = switch (ct) {
                    case LEFT -> 1;
                    case RIGHT -> -1;
                    case SHIFT_LEFT -> 10;
                    case SHIFT_RIGHT -> -10;
                    default -> 0;
                };
                if (delta != 0) {
                    z.autoClear = Math.max(0, z.autoClear + delta);
                    z.nextClear = 0;
                    save(h, z);
                }
            }
            case 16 -> {
                if (ct == ClickType.SHIFT_LEFT) {
                    int n = plugin.zones().clear(z);
                    plugin.zones().savePlaced(false);
                    plugin.msg(p, "Usunięto <white>" + n + "<gray> postawionych bloków ze strefy <white>" + z.name + "<gray>.");
                    fillEdit(h.inv, z);
                }
            }
            case 18 -> openList(p);
            case 22 -> {
                if (ct == ClickType.SHIFT_LEFT) {
                    plugin.zones().delete(z);
                    plugin.msg(p, "Usunięto strefę <white>" + z.name + "<gray>.");
                    openList(p);
                }
            }
            default -> { }
        }
    }

    private void save(Holder h, Zone z) {
        plugin.zones().saveZones();
        fillEdit(h.inv, z);
    }
}
