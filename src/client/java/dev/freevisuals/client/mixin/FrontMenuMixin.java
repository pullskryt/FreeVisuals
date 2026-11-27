package dev.freevisuals.client.mixin;

import dev.freevisuals.client.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Minecraft.class)
public abstract class FrontMenuMixin {
    @ModifyVariable(method="setScreen",at=@At("HEAD"),argsOnly=true)
    private Screen freevisuals$title(Screen screen){return MenuSkin.enabled()&&(screen instanceof TitleScreen||screen==null&&Minecraft.getInstance().level==null)?new FreeTitleScreen():screen;}
}
