package com.example.moreshadows.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes corners and overhangs darker (needs Smooth Lighting turned on). */
@Mixin(BlockBehaviour.class)
public class BlockBehaviourMixin {
    @Inject(method = "getShadeBrightness", at = @At("RETURN"), cancellable = true)
    private void moreshadows$darkerCorners(CallbackInfoReturnable<Float> cir) {
        if (cir.getReturnValueF() < 1.0F) {
            cir.setReturnValue(0.0F);
        }
    }
}
