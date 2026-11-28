package dev.freevisuals.client.mixin;
import dev.freevisuals.client.Freecam;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(Minecraft.class)
public abstract class FreecamInteractionMixin {
 @Inject(method="startAttack",at=@At("HEAD"),cancellable=true)
 private void fv$noAttack(CallbackInfoReturnable<Boolean> ci){if(Freecam.active())ci.setReturnValue(false);}
 @Inject(method="continueAttack",at=@At("HEAD"),cancellable=true)
 private void fv$noBreak(boolean held,CallbackInfo ci){if(Freecam.active())ci.cancel();}
 @Inject(method="startUseItem",at=@At("HEAD"),cancellable=true)
 private void fv$noUse(CallbackInfo ci){if(Freecam.active())ci.cancel();}
}
