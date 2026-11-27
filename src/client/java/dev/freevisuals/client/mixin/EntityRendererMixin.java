package dev.freevisuals.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.freevisuals.client.StreamerMode;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @ModifyReturnValue(method="getNameTag",at=@At("RETURN"))
    private Component freevisuals$nametag(Component original,Entity entity){
        var client=net.minecraft.client.Minecraft.getInstance();
        if(entity==client.player&&FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("selfNameTag")&&client.getConnection()!=null){var info=client.getConnection().getPlayerInfo(entity.getUUID());if(info!=null){var supplied=info.getTabListDisplayName();if(supplied!=null&&!supplied.getString().isBlank())original=supplied;}}
        if(original==null)return null;
        if(entity instanceof net.minecraft.world.entity.player.Player&&StreamerMode.active()&&FreeVisualsClient.CONFIG.enabled("streamerNickname"))return Component.literal(StreamerMode.nickname());
        String replaced=StreamerMode.replaceNickname(original.getString());
        return replaced.equals(original.getString())?original:Component.literal(replaced).withStyle(original.getStyle());
    }
}
