package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.player.LocalPlayer;
import dev.freevisuals.client.Freelook;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method="onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V",at=@At("HEAD"),cancellable=true)
    private void freevisuals$cps(long window,MouseButtonInfo info,int action,CallbackInfo ci){
        if(dev.freevisuals.client.notifications.Notifications.mouse(info.button(),action)){ci.cancel();return;}
        if(dev.freevisuals.client.render.MusicHud.click(Minecraft.getInstance(),window,info,action)){ci.cancel();return;}
        if(dev.freevisuals.client.PearlBind.mouse(info.button(),action)){ci.cancel();return;}
        dev.freevisuals.client.input.FeatureBindings.input(-100-info.button(),action);
        if(action==1)dev.freevisuals.client.render.Clicks.press(info.button());
    }
    @Inject(method="onScroll",at=@At("HEAD"),cancellable=true)
    private void fv$pearlScroll(long window,double x,double y,CallbackInfo ci){dev.freevisuals.client.input.FeatureBindings.scroll(y);if(dev.freevisuals.client.PearlBind.scroll(y))ci.cancel();}
    @Redirect(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void freevisuals$look(LocalPlayer player,double dx,double dy){
        if(dev.freevisuals.client.Freecam.active()){dev.freevisuals.client.Freecam.turn(dx,dy);return;}
        Freelook.update(Minecraft.getInstance());
        if(Freelook.active()){Freelook.turn(dx,dy);return;}
        var config=FreeVisualsClient.CONFIG;if(config==null){player.turn(dx,dy);return;}
        double factor=FreeVisualsClient.zoomFactor();
        double multiplier=dev.freevisuals.client.render.ZoomAnimation.sensitivity(factor,config.value("zoomFactor"),config.value("zoomSensitivity"));
        player.turn(dx*multiplier,dy*multiplier);
    }
}
