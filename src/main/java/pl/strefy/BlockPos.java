package pl.strefy;

import org.bukkit.block.Block;

public record BlockPos(int x, int y, int z) {
    public static BlockPos of(Block b) {
        return new BlockPos(b.getX(), b.getY(), b.getZ());
    }
}
