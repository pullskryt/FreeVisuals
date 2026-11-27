package dev.freevisuals.client.mixin;
import dev.freevisuals.client.StreamerMode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(GuiGraphics.class)
public abstract class StreamerTextMixin {
 @ModifyVariable(method="drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",at=@At("HEAD"),argsOnly=true)
 private FormattedCharSequence freevisuals$names(FormattedCharSequence text){return StreamerMode.replaceSequence(text);}
}
