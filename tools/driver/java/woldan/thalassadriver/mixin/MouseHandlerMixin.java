// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassadriver.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The mouse belongs to the person at this computer, a test client never moves or holds it. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Inject(method = "grabMouse", at = @At("HEAD"), cancellable = true)
    private void thalassadriver$leave(CallbackInfo info) {
        info.cancel();
    }
}
