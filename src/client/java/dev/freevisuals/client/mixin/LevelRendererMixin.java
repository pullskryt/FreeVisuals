package dev.freevisuals.client.mixin;

import dev.freevisuals.client.effects.ChunkAnimation;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @ModifyArgs(method="prepareChunkRenders",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/DynamicUniforms$ChunkSectionInfo;<init>(Lorg/joml/Matrix4fc;IIIFII)V"))
    private void freevisuals$chunk(Args args){args.set(0,ChunkAnimation.transform(args.get(0),args.get(1),args.get(3)));}
}
