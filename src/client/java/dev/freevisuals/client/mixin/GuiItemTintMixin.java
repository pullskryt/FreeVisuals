package dev.freevisuals.client.mixin;

import dev.freevisuals.client.render.ItemTint;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.OversizedItemRenderer;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Map;

@Mixin(GuiRenderer.class)
public abstract class GuiItemTintMixin {
    @Shadow @Final private Map<Object,OversizedItemRenderer> oversizedItemRenderers;
    @Shadow private void invalidateItemAtlas(){throw new AssertionError();}
    @Unique private long freevisuals$tintSignature;
    @Inject(method="prepareItemElements",at=@At("HEAD"))
    private void freevisuals$refreshTint(CallbackInfo ci){
        long signature=ItemTint.guiSignature();if(signature==freevisuals$tintSignature)return;
        freevisuals$tintSignature=signature;invalidateItemAtlas();
        for(var renderer:oversizedItemRenderers.values())renderer.invalidateTexture();
    }
}
