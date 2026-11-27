package dev.freevisuals.client.effects;

import net.minecraft.client.resources.sounds.*;
import net.minecraft.client.sounds.*;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.ConstantFloat;

/** Streaming file sound, following the user-provided CustomHitSounds integration. */
public final class ImportedSound extends AbstractSoundInstance {
    public ImportedSound(String stem,float volume,float pitch){
        super(Identifier.fromNamespaceAndPath("freevisuals","user/"+stem),SoundSource.UI,SoundInstance.createUnseededRandom());
        this.volume=volume;this.pitch=pitch;relative=true;attenuation=SoundInstance.Attenuation.NONE;
        sound=new Sound(identifier,ConstantFloat.of(1),ConstantFloat.of(1),1,Sound.Type.FILE,true,false,16);
    }
    public ImportedSound(String stem,float volume,float pitch,double x,double y,double z){this(stem,volume,pitch);this.x=x;this.y=y;this.z=z;relative=false;attenuation=SoundInstance.Attenuation.LINEAR;}
    @Override public WeighedSoundEvents resolve(SoundManager manager){var event=new WeighedSoundEvents(identifier,null);event.addSound(sound);return event;}
}
