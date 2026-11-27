package dev.freevisuals.client.mixin;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class LevelVisualMixin {
    private boolean freevisuals$client(){return (Object)this instanceof ClientLevel&&FreeVisualsClient.CONFIG!=null;}
    @Inject(method="getDayTime",at=@At("HEAD"),cancellable=true)
    private void freevisuals$time(CallbackInfoReturnable<Long> cir){if(freevisuals$client()&&FreeVisualsClient.CONFIG.enabled("timeChanger"))cir.setReturnValue(new long[]{6000,12000,18000}[FreeVisualsClient.CONFIG.integer("worldTime")]);}
    @Inject(method="getRainLevel",at=@At("HEAD"),cancellable=true)
    private void freevisuals$rain(float partialTick,CallbackInfoReturnable<Float> cir){if(freevisuals$client()&&FreeVisualsClient.CONFIG.enabled("weatherChanger"))cir.setReturnValue(FreeVisualsClient.CONFIG.integer("weather")==0?0f:1f);}
    @Inject(method="getThunderLevel",at=@At("HEAD"),cancellable=true)
    private void freevisuals$thunder(float partialTick,CallbackInfoReturnable<Float> cir){if(freevisuals$client()&&FreeVisualsClient.CONFIG.enabled("weatherChanger"))cir.setReturnValue(0f);}
}
