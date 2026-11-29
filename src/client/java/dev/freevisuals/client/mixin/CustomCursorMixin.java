package dev.freevisuals.client.mixin;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
/** Keep Minecraft's cached cursor state correct while substituting the window-owned image. */
@Mixin(CursorType.class)
public abstract class CustomCursorMixin {
 @Inject(method="select",at=@At("HEAD"),cancellable=true)
 private void freevisuals$cursor(Window window,CallbackInfo ci){if(dev.freevisuals.client.input.CustomCursor.apply(window.handle()))ci.cancel();}
}
