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
    @Inject(method="sendChat(Ljava/lang/String;)V",at=@At("HEAD"),cancellable=true)
    private void fv$roomChat(String text,CallbackInfo ci){var service=dev.freevisuals.client.FreeVisualsClient.ROOMS;boolean reserved=dev.freevisuals.client.online.RoomChat.route(text,()->service!=null&&service.connected(),message->service.sendRoomChat(message),notice->Minecraft.getInstance().gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("[FV Комната] "+notice).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)));if(reserved)ci.cancel();}

    @Inject(method="handleDamageEvent",at=@At("TAIL"))
    private void freevisuals$damage(ClientboundDamageEventPacket packet,CallbackInfo ci){CombatEffects.damage(packet);}
    @Inject(method="handleEntityEvent",at=@At("TAIL"))
    private void freevisuals$death(ClientboundEntityEventPacket packet,CallbackInfo ci){if(packet.getEventId()==35&&Minecraft.getInstance().level!=null)dev.freevisuals.client.effects.TotemEffects.pop(packet.getEntity(Minecraft.getInstance().level));if(packet.getEventId()==3&&Minecraft.getInstance().level!=null)CombatEffects.death(packet.getEntity(Minecraft.getInstance().level));}
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="handleEntityEvent",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
    private void freevisuals$totemSound(net.minecraft.client.multiplayer.ClientLevel level,double x,double y,double z,net.minecraft.sounds.SoundEvent event,net.minecraft.sounds.SoundSource source,float volume,float pitch,boolean delay,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){if(event==net.minecraft.sounds.SoundEvents.TOTEM_USE&&dev.freevisuals.client.effects.TotemEffects.replacesSound())dev.freevisuals.client.effects.TotemEffects.play(x,y,z);else original.call(level,x,y,z,event,source,volume,pitch,delay);}
}
