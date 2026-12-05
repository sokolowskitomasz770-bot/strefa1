package pl.strefy;

import org.bukkit.block.Block;

import java.util.HashMap;
import java.util.Map;

public class Zone {
    public final String name;
    public String world;
    public int minX, minY, minZ, maxX, maxY, maxZ;

    /** Czy gracze mogą w ogóle stawiać bloki. */
    public boolean allowPlace = true;
    /** true = gracz niszczy tylko własne bloki, false = każdy postawiony przez graczy blok. */
    public boolean ownOnly = false;
    /** Po ilu sekundach postawiony blok znika sam (0 = nigdy). */
    public int lifetime = 0;
    /** Czy zniszczone bloki dają drop. */
    public boolean drops = true;
    /** Co ile minut automatycznie czyścić bloki postawione przez graczy (0 = wyłączone). */
    public int autoClear = 0;
    /** Kiedy następne automatyczne czyszczenie (nie zapisywane). */
    public long nextClear = 0;

    /** Bloki postawione przez graczy (tylko one można niszczyć). */
    public final Map<BlockPos, Placed> placed = new HashMap<>();

    public Zone(String name) {
        this.name = name;
    }

    public boolean contains(Block b) {
        return b.getWorld().getName().equals(world)
                && b.getX() >= minX && b.getX() <= maxX
                && b.getY() >= minY && b.getY() <= maxY
                && b.getZ() >= minZ && b.getZ() <= maxZ;
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }
}
