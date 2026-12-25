package dev.randomchunks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Every full block a player can break. Colours and copper ages of one block share a single ticket in the draw. */
final class BlockPool {
    private static final String VARIANTS = "^(light_blue|light_gray|white|orange|magenta|yellow|lime|pink|gray|cyan|purple|blue|brown"
            + "|green|red|black)_(?=wool$|concrete|terracotta$|glazed|stained)|^(waxed_)?(exposed_|weathered_|oxidized_)?(?=.*copper)";

    private final List<List<BlockState>> groups;

    BlockPool(FeatureFlagSet features) {
        TreeMap<String, List<BlockState>> byName = new TreeMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            if (state.hasBlockEntity() || block.asItem() == Items.AIR || !block.isEnabled(features)) continue;
            if (PoiTypes.hasPoi(state)) continue; // looms and the like: villagers would track every single one
            if (state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) < 0) continue;
            if (!state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) continue;
            if (state.hasProperty(BlockStateProperties.PERSISTENT)) state = state.setValue(BlockStateProperties.PERSISTENT, true);
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath().replaceFirst(VARIANTS, "");
            byName.computeIfAbsent(name, n -> new ArrayList<>()).add(state);
        }
        groups = List.copyOf(byName.values());
    }

    BlockState pick(RandomSource random) {
        List<BlockState> group = groups.get(random.nextInt(groups.size()));
        return group.get(random.nextInt(group.size()));
    }

    int size() {
        return groups.stream().mapToInt(List::size).sum();
    }
}