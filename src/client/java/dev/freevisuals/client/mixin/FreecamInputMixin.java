package dev.freevisuals.client.mixin;
import dev.freevisuals.client.Freecam;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(KeyboardInput.class)
public abstract class FreecamInputMixin extends net.minecraft.client.player.ClientInput {
 @Inject(method="tick",at=@At("TAIL"))
 private void fv$freeze(CallbackInfo ci){if(Freecam.active()){this.keyPresses=net.minecraft.world.entity.player.Input.EMPTY;this.moveVector=net.minecraft.world.phys.Vec2.ZERO;}}
}
