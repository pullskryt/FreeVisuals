package dev.freevisuals.client.mixin;
import dev.freevisuals.client.StreamerMode;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
 @ModifyVariable(method="addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",at=@At("HEAD"),argsOnly=true)
 private Component freevisuals$streamer(Component component){return StreamerMode.transform(component);}
}
