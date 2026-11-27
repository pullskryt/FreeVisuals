package dev.freevisuals.client.mixin;
import dev.freevisuals.client.render.HudTransitions;
import net.minecraft.client.gui.render.state.GuiTextRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(GuiTextRenderState.class)
public abstract class HudGuiTextMixin {
 @Inject(method="ensurePrepared",at=@At("HEAD"))private void fv$source(CallbackInfoReturnable<?> ci){HudTransitions.source(this,2);}
}
