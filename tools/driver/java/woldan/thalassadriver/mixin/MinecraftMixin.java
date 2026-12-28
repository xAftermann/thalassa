// Thalassa
// woldan wno91x xafterman xaeonn
// Copyright 2026. All rights reserved.
package woldan.thalassadriver.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import woldan.thalassadriver.Driver;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void thalassadriver$tick(CallbackInfo info) {
        Driver.tick((Minecraft) (Object) this);
    }
}
