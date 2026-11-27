package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.MenuSkin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingMenuMixin {
    @Shadow private LevelLoadTracker loadTracker;
    @Inject(method="renderBackground",at=@At("HEAD"),cancellable=true)
    private void freevisuals$background(GuiGraphics g,int mx,int my,float delta,CallbackInfo ci){if(MenuSkin.enabled())ci.cancel();}
    @Inject(method="render",at=@At("HEAD"),cancellable=true)
    private void freevisuals$loading(GuiGraphics g,int mx,int my,float delta,CallbackInfo ci){if(MenuSkin.loading(g,loadTracker.serverProgress(),"Загружаем мир…",1))ci.cancel();}
}
