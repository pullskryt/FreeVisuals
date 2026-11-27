package dev.freevisuals.client.mixin;
import dev.freevisuals.client.render.HudTransitions;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(GuiItemRenderState.class)
public abstract class HudGuiItemMixin {
 @Inject(method="itemStackRenderState",at=@At("HEAD"))private void fv$source(CallbackInfoReturnable<?> ci){HudTransitions.source(this,1);}
}
