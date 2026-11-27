package dev.freevisuals.client.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.freevisuals.client.ui.VoiceChatSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** All targets belong to Minecraft; starting without Simple Voice Chat needs no optional classes. */
@Mixin(GuiGraphics.class)
public abstract class VoiceChatGraphicsMixin {
    @Inject(method="blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",at=@At("HEAD"),cancellable=true)
    private void freevisuals$voicePanel(RenderPipeline pipeline,Identifier id,int x,int y,float u,float v,int w,int h,int uw,int vh,int tw,int th,int color,CallbackInfo ci){if(VoiceChatSkin.panelTexture(id,u,w))ci.cancel();}
    @Inject(method="blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",at=@At("HEAD"),cancellable=true)
    private void freevisuals$voiceIcon(RenderPipeline pipeline,Identifier id,int x,int y,int w,int h,int color,CallbackInfo ci){if(VoiceChatSkin.icon((GuiGraphics)(Object)this,id,x,y,w,h,false))ci.cancel();}
    @Inject(method="blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",at=@At("HEAD"),cancellable=true)
    private void freevisuals$voiceToggleIcon(RenderPipeline pipeline,Identifier id,int tw,int th,int u,int v,int x,int y,int w,int h,int color,CallbackInfo ci){if(VoiceChatSkin.icon((GuiGraphics)(Object)this,id,x,y,w,h,u>0))ci.cancel();}
    @ModifyVariable(method="drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",at=@At("HEAD"),argsOnly=true,ordinal=2)
    private int freevisuals$voiceText(int color){return VoiceChatSkin.textColor(color);}
}
