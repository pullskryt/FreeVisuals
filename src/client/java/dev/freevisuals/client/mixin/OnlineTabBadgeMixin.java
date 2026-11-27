package dev.freevisuals.client.mixin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.freevisuals.client.online.OnlineCosmetics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(PlayerTabOverlay.class)
public abstract class OnlineTabBadgeMixin {
 @ModifyReturnValue(method="getNameForDisplay",at=@At("RETURN"))private Component fv$online(Component name,PlayerInfo player){return OnlineCosmetics.badge(name,player.getProfile().id());}
}
