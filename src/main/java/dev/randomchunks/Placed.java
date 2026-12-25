package dev.randomchunks;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.List;

/** Blocks that players put into a chunk before it changed. They are not natural, so they stay. */
public final class Placed {
    static final AttachmentType<List<Long>> POSITIONS =
            AttachmentRegistry.createPersistent(RandomChunks.id("placed"), Codec.LONG.listOf());

    private Placed() {
    }

    public static void remember(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) return;
        add(server, pos);
        // Doors, beds and tall plants also fill a second block.
        BlockState state = level.getBlockState(pos);
        for (Direction side : Direction.values()) {
            BlockPos near = pos.relative(side);
            if (state.getBlock().asItem().getDefaultMaxStackSize() == 1 || side == Direction.UP) {
                if (level.isLoaded(near) && level.getBlockState(near).is(state.getBlock())) add(server, near);
            }
        }
    }

    private static void add(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.hasAttached(RandomChunks.CHANGED)) return;
        List<Long> all = new ArrayList<>(chunk.getAttachedOrElse(POSITIONS, List.of()));
        if (all.contains(pos.asLong())) return;
        all.add(pos.asLong());
        chunk.setAttached(POSITIONS, List.copyOf(all));
    }
}