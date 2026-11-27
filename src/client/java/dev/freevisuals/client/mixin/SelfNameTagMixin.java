package dev.freevisuals.client.mixin;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AvatarRenderer.class)
public abstract class SelfNameTagMixin {
 @Inject(method="shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z",at=@At("HEAD"),cancellable=true)
 private void freevisuals$self(Avatar avatar,double distance,CallbackInfoReturnable<Boolean> ci){var c=Minecraft.getInstance();if(FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("selfNameTag")&&avatar==c.player&&!c.options.hideGui&&!c.options.getCameraType().isFirstPerson()&&!avatar.isInvisible())ci.setReturnValue(true);}
}
