package dev.freevisuals.client.mixin;

import dev.freevisuals.client.effects.CombatEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method="handleDamageEvent",at=@At("TAIL"))
    private void freevisuals$damage(ClientboundDamageEventPacket packet,CallbackInfo ci){CombatEffects.damage(packet);}
    @Inject(method="handleEntityEvent",at=@At("TAIL"))
    private void freevisuals$death(ClientboundEntityEventPacket packet,CallbackInfo ci){if(packet.getEventId()==3&&Minecraft.getInstance().level!=null)CombatEffects.death(packet.getEntity(Minecraft.getInstance().level));}
}
