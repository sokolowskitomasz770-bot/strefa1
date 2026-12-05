package pl.strefy;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;

import java.util.List;

public class ProtectListener implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final StrefyPlugin plugin;

    public ProtectListener(StrefyPlugin plugin) {
        this.plugin = plugin;
    }

    /** Admin w trybie kreatywnym z uprawnieniem może budować i niszczyć wszystko. */
    private boolean bypass(Player p) {
        return p.getGameMode() == GameMode.CREATIVE && p.hasPermission("nemostrefy.bypass");
    }

    private void deny(Player p, String text) {
        p.sendActionBar(MM.deserialize("<red>" + text));
    }

    private void track(Block b, Player p, long now) {
        Zone z = plugin.zoneAt(b);
        if (z == null) return;
        z.placed.put(BlockPos.of(b), new Placed(p.getUniqueId(), now));
    }

    // ---------- stawianie ----------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Zone z = plugin.zoneAt(e.getBlock());
        if (z == null) return;
        Player p = e.getPlayer();
        if (bypass(p)) return;
        if (!z.allowPlace) {
            e.setCancelled(true);
            deny(p, "Stawianie bloków jest tu wyłączone.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlaced(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        if (bypass(p)) return;
        long now = System.currentTimeMillis();
        Block b = e.getBlock();
        track(b, p, now);
        if (e instanceof BlockMultiPlaceEvent multi) {
            for (BlockState s : multi.getReplacedBlockStates()) track(s.getBlock(), p, now);
        }
        if (b.getBlockData() instanceof Door) {
            track(b.getRelative(BlockFace.UP), p, now);
        }
    }

    // ---------- niszczenie ----------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        Zone z = plugin.zoneAt(b);
        if (z == null) return;
        Player p = e.getPlayer();
        if (bypass(p)) return;

        Placed pl = z.placed.get(BlockPos.of(b));
        if (pl == null) {
            e.setCancelled(true);
            deny(p, "To część mapy - nie możesz tego zniszczyć.");
            return;
        }
        if (z.ownOnly && !pl.owner().equals(p.getUniqueId())) {
            e.setCancelled(true);
            deny(p, "To nie Twój blok.");
            return;
        }
        if (!z.drops) e.setDropItems(false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBroken(BlockBreakEvent e) {
        Zone z = plugin.zoneAt(e.getBlock());
        if (z == null) return;
        z.placed.remove(BlockPos.of(e.getBlock()));
    }

    // ---------- eksplozje ----------

    private void explosion(List<Block> blocks) {
        blocks.removeIf(b -> {
            Zone z = plugin.zoneAt(b);
            if (z == null) return false;
            BlockPos pos = BlockPos.of(b);
            if (z.placed.containsKey(pos)) {
                z.placed.remove(pos);
                return false; // postawiony przez gracza - może wybuchnąć
            }
            return true; // mapa - chroniona
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent e) {
        explosion(e.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent e) {
        explosion(e.blockList());
    }

    // ---------- inne sposoby niszczenia mapy ----------

    private boolean touchesZone(List<Block> blocks, BlockFace dir) {
        for (Block b : blocks) {
            if (plugin.zoneAt(b) != null
                    || plugin.zoneAt(b.getRelative(dir)) != null
                    || plugin.zoneAt(b.getRelative(dir.getOppositeFace())) != null) {
                return true;
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent e) {
        if (touchesZone(e.getBlocks(), e.getDirection())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent e) {
        if (touchesZone(e.getBlocks(), e.getDirection())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent e) {
        if (plugin.zoneAt(e.getBlock()) == null || bypass(e.getPlayer())) return;
        e.setCancelled(true);
        deny(e.getPlayer(), "Wiadra są tu wyłączone.");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent e) {
        if (plugin.zoneAt(e.getBlock()) == null || bypass(e.getPlayer())) return;
        e.setCancelled(true);
        deny(e.getPlayer(), "Wiadra są tu wyłączone.");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent e) {
        if (plugin.zoneAt(e.getBlock()) != null) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent e) {
        if (plugin.zoneAt(e.getBlock()) == null) return;
        Player p = e.getPlayer();
        if (p != null && bypass(p)) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityChange(EntityChangeBlockEvent e) {
        if (e.getEntity() instanceof Player || e.getEntity() instanceof FallingBlock) return;
        Zone z = plugin.zoneAt(e.getBlock());
        if (z == null) return;
        if (!z.placed.containsKey(BlockPos.of(e.getBlock()))) e.setCancelled(true);
    }
}
