package com.example.moreshadows.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.CardinalLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes the sides and bottoms of blocks darker. Smaller number = darker. */
@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    @Inject(method = "cardinalLighting", at = @At("RETURN"), cancellable = true)
    private void moreshadows$darkerSides(CallbackInfoReturnable<CardinalLighting> cir) {
        CardinalLighting old = cir.getReturnValue();
        cir.setReturnValue(new CardinalLighting(
                old.down() * 0.70F,
                old.up() * 0.95F,
                old.north() * 0.82F,
                old.south() * 0.82F,
                old.west() * 0.72F,
                old.east() * 0.72F));
    }
}
