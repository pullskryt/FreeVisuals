package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.VoiceChatSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class VoiceChatScreenMixin {
    @Inject(method="renderWithTooltipAndSubtitles",at=@At("HEAD"))
    private void freevisuals$voiceBegin(GuiGraphics g,int x,int y,float delta,CallbackInfo ci){VoiceChatSkin.background((Screen)(Object)this,g);dev.freevisuals.client.ui.ClosingWindows.begin((Screen)(Object)this);}
    @Inject(method="renderWithTooltipAndSubtitles",at=@At("RETURN"))
    private void freevisuals$voiceEnd(GuiGraphics g,int x,int y,float delta,CallbackInfo ci){VoiceChatSkin.end();}
    @Inject(method={"renderTransparentBackground","renderBlurredBackground"},at=@At("HEAD"),cancellable=true)
    private void freevisuals$voiceBackground(GuiGraphics g,CallbackInfo ci){if(VoiceChatSkin.active())ci.cancel();}
    @Inject(method="renderPanorama",at=@At("HEAD"),cancellable=true)
    private void freevisuals$voicePanorama(GuiGraphics g,float delta,CallbackInfo ci){if(VoiceChatSkin.active())ci.cancel();}
}
