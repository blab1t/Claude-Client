package dev.claudeclient.util;

import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Finds beds around the player, a few chunks per tick so there is no lag spike. */
public final class BedScanner {
    private static final int CHUNKS_PER_TICK = 4;
    private static final Minecraft mc = Minecraft.getMinecraft();

    private final Map<ChunkCoordIntPair, List<BlockPos>> found = new HashMap<>();
    private World scanned;
    private int cursor;

    /** Call once per tick with a world loaded. */
    public void update(int radius) {
        if (scanned != mc.theWorld) {
            scanned = mc.theWorld;
            found.clear();
        }
        int side = radius * 2 + 1;
        for (int i = 0; i < CHUNKS_PER_TICK; i++) {
            cursor = (cursor + 1) % (side * side);
            int x = mc.thePlayer.chunkCoordX + cursor % side - radius, z = mc.thePlayer.chunkCoordZ + cursor / side - radius;
            List<BlockPos> beds = findBeds(mc.theWorld.getChunkFromChunkCoords(x, z));
            ChunkCoordIntPair key = new ChunkCoordIntPair(x, z);
            if (beds.isEmpty()) found.remove(key);
            else found.put(key, beds);
        }
    }

    /** Head halves of all beds that still stand. */
    public List<BlockPos> beds() {
        List<BlockPos> beds = new ArrayList<>();
        for (List<BlockPos> list : found.values()) {
            for (BlockPos head : list) {
                if (isHead(mc.theWorld.getBlockState(head))) beds.add(head);
            }
        }
        return beds;
    }

    public void clear() {
        found.clear();
    }

    public static BlockPos footOf(BlockPos head) {
        return head.offset(mc.theWorld.getBlockState(head).getValue(BlockBed.FACING).getOpposite());
    }

    private static List<BlockPos> findBeds(Chunk chunk) {
        List<BlockPos> found = new ArrayList<>();
        for (ExtendedBlockStorage section : chunk.getBlockStorageArray()) {
            if (section == null || section.isEmpty()) continue;
            for (int i = 0; i < 4096; i++) {
                int x = i & 15, z = i >> 4 & 15, y = i >> 8;
                IBlockState state = section.get(x, y, z);
                if (isHead(state)) found.add(new BlockPos(chunk.xPosition * 16 + x, section.getYLocation() + y, chunk.zPosition * 16 + z));
            }
        }
        return found;
    }

    public static boolean isHead(IBlockState state) {
        return state.getBlock() == Blocks.bed && state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD;
    }
}
