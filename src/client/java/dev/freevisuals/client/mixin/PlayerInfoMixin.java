package dev.freevisuals.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.freevisuals.client.StreamerMode;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
    @ModifyReturnValue(method="getTabListDisplayName",at=@At("RETURN"))
    private Component freevisuals$tab(Component original){
        return StreamerMode.tab(original,((PlayerInfo)(Object)this).getProfile().name());
    }
}
