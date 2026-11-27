package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DebugScreenEntryList.class)
public abstract class DebugEntriesMixin {
    @Inject(method="isCurrentlyEnabled",at=@At("HEAD"),cancellable=true)
    private void freevisuals$hitboxes(Identifier entry,CallbackInfoReturnable<Boolean> cir){if(FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("hitboxes")&&entry.equals(DebugScreenEntries.ENTITY_HITBOXES))cir.setReturnValue(true);}
}
