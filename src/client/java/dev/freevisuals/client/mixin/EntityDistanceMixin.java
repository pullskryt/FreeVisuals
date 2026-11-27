package dev.freevisuals.client.mixin;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(EntityRenderer.class)
public abstract class EntityDistanceMixin {
 @Inject(method="shouldRender",at=@At("HEAD"),cancellable=true)
 private void freevisuals$distance(Entity entity,Frustum frustum,double x,double y,double z,CallbackInfoReturnable<Boolean> ci){var s=FreeVisualsClient.CONFIG;if(s!=null&&s.enabled("optEntityDistance")&&entity.distanceToSqr(x,y,z)>s.value("optEntityRange")*s.value("optEntityRange"))ci.setReturnValue(false);}
}
