package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import dev.freevisuals.client.Freelook;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Redirect(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void freevisuals$look(LocalPlayer player,double dx,double dy){
        Freelook.update(Minecraft.getInstance());
        if(Freelook.active()){Freelook.turn(dx,dy);return;}
        var config=FreeVisualsClient.CONFIG;if(config==null){player.turn(dx,dy);return;}
        double factor=FreeVisualsClient.zoomFactor();
        double multiplier=dev.freevisuals.client.render.ZoomAnimation.sensitivity(factor,config.value("zoomFactor"),config.value("zoomSensitivity"));
        player.turn(dx*multiplier,dy*multiplier);
    }
}
