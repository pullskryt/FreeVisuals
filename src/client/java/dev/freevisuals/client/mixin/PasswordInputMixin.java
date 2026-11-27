package dev.freevisuals.client.mixin;
import dev.freevisuals.client.render.PasswordBlur;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(EditBox.class)
public abstract class PasswordInputMixin {
 @Shadow private String value;@Shadow private int displayPos;@Shadow private int cursorPos;@Unique private int freevisuals$part;
 @Inject(method="renderWidget",at=@At("HEAD")) private void freevisuals$begin(GuiGraphics g,int x,int y,float t,CallbackInfo ci){freevisuals$part=0;}
 @Redirect(method="renderWidget",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V"))
 private void freevisuals$blur(GuiGraphics g,Font font,FormattedCharSequence text,int x,int y,int color,boolean shadow){int part=freevisuals$part++,offset=part==0?displayPos:cursorPos;if(!PasswordBlur.draw(g,font,text,x,y,color,shadow,value,offset,part))g.drawString(font,text,x,y,color,shadow);}
}
