package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.MenuSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private ReloadInstance reload;
    @Shadow private long fadeOutStart;
    @Shadow private long fadeInStart;
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void freevisuals$loading(GuiGraphics g,int mx,int my,float delta,CallbackInfo ci){
        if(!MenuSkin.enabled())return;long now=Util.getMillis();if(fadeInStart==-1)fadeInStart=now;
        float fade=fadeOutStart<0?0:(now-fadeOutStart)/1000f;
        if(fade>=1){minecraft.setOverlay(null);if(minecraft.screen!=null)minecraft.screen.renderWithTooltipAndSubtitles(g,mx,my,delta);ci.cancel();return;}
        if(MenuSkin.loading(g,reload.getActualProgress(),reload.isDone()?"Готово к полёту":"Загружаем ресурсы…",1-Math.clamp(fade-1,0,1))){if(fade>=2)minecraft.setOverlay(null);ci.cancel();}
    }
}
