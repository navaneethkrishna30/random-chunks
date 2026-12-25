package dev.randomchunks;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LightEngine;

import java.util.List;

/** Swaps all natural blocks of a chunk at once. Writes the sections directly, as 60,000 normal block changes would freeze the server. */
final class ChunkChanger {
    private ChunkChanger() {
    }

    static int change(ServerLevel level, LevelChunk chunk, BlockState block) {
        LongOpenHashSet placed = new LongOpenHashSet(chunk.getAttachedOrElse(Placed.POSITIONS, List.of()));
        BlockState air = Blocks.AIR.defaultBlockState();
        var light = level.getChunkSource().getLightEngine();
        var pos = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        int changed = 0;
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir()) continue;
            int sectionY = chunk.getSectionYFromSectionIndex(i);
            int minY = SectionPos.sectionToBlockCoord(sectionY);
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState old = section.getBlockState(x, y, z);
                if (old.isAir()) continue;
                pos.set(minX + x, minY + y, minZ + z);
                if (placed.contains(pos.asLong()) || stays(level, pos, old)) continue;
                // Grass, flowers and torches go away. As full blocks they would only be clutter to walk around.
                boolean plant = old.getFluidState().isEmpty() && old.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
                BlockState now = plant ? air : block;
                if (old == now) continue;
                section.setBlockState(x, y, z, now, false);
                changed++;
                level.updatePOIOnBlockStateChange(pos.immutable(), old, now);
                if (LightEngine.hasDifferentLightProperties(old, now)) light.checkBlock(pos.immutable());
            }
            if (section.hasOnlyAir()) light.updateSectionStatus(SectionPos.of(chunk.getPos(), sectionY), true);
        }
        if (changed == 0) return 0;
        Heightmap.primeHeightmaps(chunk, ChunkStatus.FULL.heightmapsAfter());
        chunk.getSkyLightSources().fillFrom(chunk);
        chunk.markUnsaved();
        var packet = new ClientboundLevelChunkWithLightPacket(chunk, light, null, null);
        for (ServerPlayer p : level.getChunkSource().chunkMap.getPlayers(chunk.getPos(), false)) p.connection.send(packet);
        return changed;
    }

    /** What the game needs to be beaten, and anything that holds items or data. */
    private static boolean stays(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.hasBlockEntity() || state.is(Blocks.BEDROCK) || state.is(Blocks.END_PORTAL_FRAME) || state.is(Blocks.NETHER_PORTAL)
                || state.is(Blocks.DRAGON_EGG)) return true;
        if (!state.is(Blocks.OBSIDIAN)) return false;
        for (Direction side : Direction.values()) {
            BlockPos near = pos.relative(side);
            if (level.isLoaded(near) && level.getBlockState(near).is(Blocks.NETHER_PORTAL)) return true;
        }
        return false;
    }
}