package dev.freevisuals.client.mixin;
import dev.freevisuals.client.render.HudTransitions;
import net.minecraft.client.gui.render.state.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(GuiRenderState.class)
public abstract class HudGuiStateMixin {
 @Inject(method="submitGuiElement",at=@At("HEAD"))private void fv$element(GuiElementRenderState state,CallbackInfo ci){HudTransitions.record(0,state);}
 @Inject(method="submitBlitToCurrentLayer",at=@At("HEAD"))private void fv$blit(BlitRenderState state,CallbackInfo ci){HudTransitions.record(0,state);}
 @Inject(method="submitGlyphToCurrentLayer",at=@At("HEAD"))private void fv$glyph(GuiElementRenderState state,CallbackInfo ci){HudTransitions.record(0,state);}
 @Inject(method="submitItem",at=@At("HEAD"))private void fv$item(GuiItemRenderState state,CallbackInfo ci){HudTransitions.record(1,state);}
 @Inject(method="submitText",at=@At("HEAD"))private void fv$text(GuiTextRenderState state,CallbackInfo ci){HudTransitions.record(2,state);}
}
