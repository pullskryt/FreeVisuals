package dev.freevisuals.client.mixin;

import dev.freevisuals.client.effects.*;
import net.minecraft.client.sounds.*;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.nio.file.Files;
import java.util.concurrent.*;

@Mixin(SoundBufferLibrary.class)
public abstract class SoundBufferLibraryMixin {
    @Inject(method="getStream",at=@At("HEAD"),cancellable=true)
    private void freevisuals$fileStream(Identifier id,boolean looping,CallbackInfoReturnable<CompletableFuture<AudioStream>> cir){
        var file=CustomSounds.forIdentifier(id);if(file==null)return;
        cir.setReturnValue(CompletableFuture.supplyAsync(()->{try{return file.toString().endsWith(".wav")?new PcmAudioStream(file):new JOrbisAudioStream(Files.newInputStream(file));}catch(Exception e){throw new CompletionException(e);}}));
    }
}
