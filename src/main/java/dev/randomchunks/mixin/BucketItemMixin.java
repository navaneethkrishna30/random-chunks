package dev.randomchunks.mixin;

import dev.randomchunks.Placed;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
abstract class BucketItemMixin {
    @Inject(method = "emptyContents", at = @At("RETURN"))
    private void randomChunks$remember(LivingEntity user, Level level, BlockPos pos, BlockHitResult hit, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValue()) Placed.remember(level, pos);
    }
}