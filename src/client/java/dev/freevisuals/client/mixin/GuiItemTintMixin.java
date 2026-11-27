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
    @Shadow @Final private net.minecraft.client.gui.render.state.GuiRenderState renderState;
    @Inject(method="render",at=@At("HEAD"))private void fv$exits(CallbackInfo ci){dev.freevisuals.client.render.HudTransitions.endGuiFrame(renderState);}
    @Inject(method="prepareItemElements",at=@At("HEAD"))private void fv$itemsStart(CallbackInfo ci){dev.freevisuals.client.render.HudTransitions.conversion(1);}
    @Inject(method="prepareItemElements",at=@At("TAIL"))private void fv$itemsEnd(CallbackInfo ci){dev.freevisuals.client.render.HudTransitions.conversion(0);}
    @Inject(method="prepareText",at=@At("HEAD"))private void fv$textStart(CallbackInfo ci){dev.freevisuals.client.render.HudTransitions.conversion(2);}
    @Inject(method="prepareText",at=@At("TAIL"))private void fv$textEnd(CallbackInfo ci){dev.freevisuals.client.render.HudTransitions.conversion(0);}
    @ModifyVariable(method="addElementToMesh",at=@At("HEAD"),argsOnly=true)private net.minecraft.client.gui.render.state.GuiElementRenderState fv$animate(net.minecraft.client.gui.render.state.GuiElementRenderState state){return dev.freevisuals.client.render.HudTransitions.wrap(state);}

    @Shadow private void invalidateItemAtlas(){throw new AssertionError();}
    @Unique private long freevisuals$tintSignature;
    @Inject(method="prepareItemElements",at=@At("HEAD"))
    private void freevisuals$refreshTint(CallbackInfo ci){
        long signature=ItemTint.guiSignature();if(signature==freevisuals$tintSignature)return;
        freevisuals$tintSignature=signature;invalidateItemAtlas();
        for(var renderer:oversizedItemRenderers.values())renderer.invalidateTexture();
    }
}
