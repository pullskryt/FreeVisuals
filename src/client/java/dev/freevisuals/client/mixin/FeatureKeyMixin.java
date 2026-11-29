package dev.freevisuals.client.mixin;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(KeyboardHandler.class)
public abstract class FeatureKeyMixin {
 @Inject(method="keyPress(JILnet/minecraft/client/input/KeyEvent;)V",at=@At("HEAD"))
 private void freevisuals$featureKey(long window,int action,KeyEvent event,CallbackInfo ci){var c=Minecraft.getInstance();if(c.getWindow()!=null&&window==c.getWindow().handle())dev.freevisuals.client.input.FeatureBindings.input(event.key(),action);}
}
