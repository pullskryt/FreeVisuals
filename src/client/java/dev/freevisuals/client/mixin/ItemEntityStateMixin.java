package dev.freevisuals.client.mixin;

import dev.freevisuals.client.render.ItemPhysicsState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.*;

@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityStateMixin implements ItemPhysicsState {
    @Unique private boolean freevisuals$grounded;
    public boolean freevisuals$grounded(){return freevisuals$grounded;}
    public void freevisuals$grounded(boolean value){freevisuals$grounded=value;}
}
