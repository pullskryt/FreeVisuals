package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.mojang.blaze3d.textures.GpuTextureView;

/** Recolor the vanilla hurt-overlay rows, preserving its original blend alpha. */
@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin {
    @Shadow @Final private DynamicTexture texture;
    @Unique private int freevisuals$lastColor=Integer.MIN_VALUE;
    @Inject(method="getTextureView",at=@At("HEAD"))
    private void freevisuals$hitColor(CallbackInfoReturnable<GpuTextureView> cir){
        var config=FreeVisualsClient.CONFIG;int vanilla=-1291911168;
        int color=config!=null&&config.enabled("hitColor")?(vanilla&0xFF000000)|switch(config.integer("hitColorTint")){case 1->0xFF83CF;case 2->0x78CCFF;default->config.accent();}:vanilla;
        if(color==freevisuals$lastColor)return;freevisuals$lastColor=color;
        var pixels=texture.getPixels();if(pixels==null)return;
        for(int y=0;y<8;y++)for(int x=0;x<16;x++)pixels.setPixel(x,y,color);
        texture.upload();
    }
}
