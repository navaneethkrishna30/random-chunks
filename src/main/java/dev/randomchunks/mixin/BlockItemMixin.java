package dev.randomchunks.mixin;

import dev.randomchunks.Placed;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    @Inject(method = "place", at = @At("RETURN"))
    private void randomChunks$remember(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> result) {
        if (result.getReturnValue().consumesAction()) Placed.remember(context.getLevel(), context.getClickedPos());
    }
}