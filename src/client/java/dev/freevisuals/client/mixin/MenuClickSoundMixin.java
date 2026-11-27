package dev.freevisuals.client.mixin;
import dev.freevisuals.client.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AbstractWidget.class)
public abstract class MenuClickSoundMixin {
 @Inject(method="playDownSound",at=@At("HEAD"),cancellable=true)
 private void freevisuals$click(SoundManager manager,CallbackInfo ci){var screen=Minecraft.getInstance().screen;if(MenuSkin.applies(screen)){UiSounds.click();ci.cancel();}}
}
