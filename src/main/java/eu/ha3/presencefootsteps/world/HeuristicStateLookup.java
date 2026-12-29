package eu.ha3.presencefootsteps.world;

import java.util.Optional;
import java.util.function.Function;

import org.jetbrains.annotations.Nullable;

import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;

public class HeuristicStateLookup {
    private final Function<Block, Optional<Block>> leafBlockCache = Util.memoize(block -> {
        String id = BuiltInRegistries.BLOCK.getKey(block).getPath();

        for (String part : id.split("_")) {
            Optional<Block> leavesBlock = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(part + "_leaves"));
            if (leavesBlock.isPresent()) {
                return leavesBlock;
            }
        }

        return Optional.empty();
    });

    @Nullable
    public Block getMostSimilar(Block block) {
        if (block.getSoundType(block.defaultBlockState()).getStepSound() == SoundEvents.GRASS_STEP) {
            return leafBlockCache.apply(block).orElse(null);
        }
        return null;
    }
}
