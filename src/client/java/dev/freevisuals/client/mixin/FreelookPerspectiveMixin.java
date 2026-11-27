package dev.freevisuals.client.mixin;

import dev.freevisuals.client.Freelook;
import net.minecraft.client.CameraType;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Options.class)
public abstract class FreelookPerspectiveMixin {
    @Inject(method="getCameraType",at=@At("RETURN"),cancellable=true)
    private void freevisuals$borrowView(CallbackInfoReturnable<CameraType> ci){ci.setReturnValue(Freelook.perspective(ci.getReturnValue()));}
    // A real F5 or another mod changing perspective wins over our temporary view.
    @Inject(method="setCameraType",at=@At("HEAD"))
    private void freevisuals$externalView(CameraType view,CallbackInfo ci){Freelook.perspectiveChanged();}
}
