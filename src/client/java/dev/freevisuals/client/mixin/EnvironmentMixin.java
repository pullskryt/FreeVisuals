package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.attribute.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeSystem.class)
public abstract class EnvironmentMixin {
    @Inject(method="getValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/attribute/SpatialAttributeInterpolator;)Ljava/lang/Object;",at=@At("RETURN"),cancellable=true)
    private void freevisuals$worldColor(EnvironmentAttribute<?> attribute,net.minecraft.world.phys.Vec3 pos,SpatialAttributeInterpolator interpolator,CallbackInfoReturnable<Object> cir){
        var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("customWorld"))return;var c=Minecraft.getInstance();if(c.level==null||c.level.environmentAttributes()!=(Object)this)return;
        if(attribute==EnvironmentAttributes.SKY_COLOR&&!s.enabled("skyTint")||attribute==EnvironmentAttributes.FOG_COLOR&&!s.enabled("fogTint"))return;
        if(attribute!=EnvironmentAttributes.SKY_COLOR&&attribute!=EnvironmentAttributes.FOG_COLOR)return;
        if(cir.getReturnValue() instanceof Integer original){int color=s.integer("worldColor"),out=original&0xFF000000;double t=s.value("worldTint")/100;for(int shift:new int[]{16,8,0})out|=(int)Math.round(((original>>shift)&255)*(1-t)+((color>>shift)&255)*t)<<shift;cir.setReturnValue(out);}
    }
}
