package dev.freevisuals.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
    @ModifyExpressionValue(method="updateLightTexture",at=@At(value="INVOKE",target="Ljava/lang/Double;floatValue()F",ordinal=1))
    private float freevisuals$brightness(float original){return FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("fullbright")?(float)FreeVisualsClient.CONFIG.value("brightness"):original;}
}
