package dev.randomchunks;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.Codec;
import dev.challengecore.Challenge;
import dev.challengecore.ChallengeCore;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RandomChunks implements ModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("Random Chunks");

    /** On a chunk: the block it turned into. */
    static final AttachmentType<String> CHANGED = AttachmentRegistry.createPersistent(id("changed"), Codec.STRING);
    /** On the overworld: how often each block came up. */
    private static final AttachmentType<Map<String, Integer>> DRAWN =
            AttachmentRegistry.createPersistent(id("drawn"), Codec.unboundedMap(Codec.STRING, Codec.INT));

    private record Place(ServerLevel level, long chunk) {
    }

    private final Challenge challenge = Challenge.register("random-chunks", "Random Chunks",
            "Every new chunk you enter turns into a random block.").onChange(server -> this.lastPlace.clear());
    private final Map<UUID, Place> lastPlace = new HashMap<>();
    private BlockPool pool;

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("random-chunks", path);
    }

    @Override
    public void onInitialize() {
        Placed.POSITIONS.identifier(); // registers it before any world loads
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            pool = new BlockPool(server.overworld().enabledFeatures());
            LOG.info("{} blocks to draw from", pool.size());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> lastPlace.clear());
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(Commands.literal("randomchunks")
                .then(Commands.literal("stats").executes(c -> stats(c.getSource())))
                .then(op("start").executes(c -> ChallengeCore.report(c.getSource(), challenge,
                        challenge.start(c.getSource().getServer()), "is already on for everyone")))
                .then(op("stop").executes(c -> ChallengeCore.report(c.getSource(), challenge,
                        challenge.stop(c.getSource().getServer()), "is already off")))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> op(String name) {
        return Commands.literal(name).requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
    }

    private void tick(MinecraftServer server) {
        if (pool == null || !challenge.isRunning(server)) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || !player.isAlive() || !challenge.affects(player)) continue;
            ServerLevel level = player.level();
            int x = player.getBlockX() >> 4;
            int z = player.getBlockZ() >> 4;
            Place here = new Place(level, (long) x << 32 | z & 0xFFFFFFFFL);
            if (here.equals(lastPlace.get(player.getUUID()))) continue;
            LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue; // still loading, try again next tick
            lastPlace.put(player.getUUID(), here);
            enter(level, chunk, player);
        }
    }

    private void enter(ServerLevel level, LevelChunk chunk, ServerPlayer player) {
        String name = chunk.getAttached(CHANGED);
        if (name == null) {
            long start = System.nanoTime();
            BlockState block = pool.pick(level.getRandom());
            name = BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString();
            int count = ChunkChanger.change(level, chunk, block);
            chunk.setAttached(CHANGED, name);
            chunk.removeAttached(Placed.POSITIONS);
            if (count == 0) return;
            Map<String, Integer> drawn = new HashMap<>(level.getServer().overworld().getAttachedOrElse(DRAWN, Map.of()));
            drawn.merge(name, 1, Integer::sum);
            level.getServer().overworld().setAttached(DRAWN, Map.copyOf(drawn));
            for (ServerPlayer p : level.players()) free(level, p);
            LOG.info("{} entered {}: {} blocks are now {} ({} ms)", player.getName().getString(), chunk.getPos(), count, name,
                    (System.nanoTime() - start) / 1_000_000);
        }
        player.sendOverlayMessage(BuiltInRegistries.BLOCK.getValue(Identifier.parse(name)).getName().withStyle(ChatFormatting.GOLD));
    }

    /** Water turns solid too, so a swimmer is lifted out instead of being buried. */
    private static void free(ServerLevel level, ServerPlayer player) {
        if (player.isSpectator() || level.noCollision(player)) return;
        for (int y = player.getBlockY() + 1; y <= level.getMaxY() + 1; y++) {
            if (level.noCollision(player, player.getBoundingBox().move(0, y - player.getY(), 0))) {
                player.teleportTo(player.getX(), y, player.getZ());
                return;
            }
        }
    }

    private int stats(CommandSourceStack source) {
        Map<String, Integer> drawn = source.getServer().overworld().getAttachedOrElse(DRAWN, Map.of());
        int chunks = drawn.values().stream().mapToInt(Integer::intValue).sum();
        source.sendSuccess(() -> Component.literal( chunks + " chunks changed, " + drawn.size() + " of " + pool.size() + " blocks found."), false);
        return 1;
    }
}