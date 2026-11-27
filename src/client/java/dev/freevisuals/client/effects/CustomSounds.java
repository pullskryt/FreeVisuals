package dev.freevisuals.client.effects;

import dev.freevisuals.client.FreeVisualsClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.resources.Identifier;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class CustomSounds {
    public record Imported(String file,String name){}
    public static Path directory(){return FabricLoader.getInstance().getConfigDir().resolve("freevisuals/sounds");}
    public static Imported importFile(Path source)throws IOException{
        if(!Files.isRegularFile(source)||Files.size(source)>64*1024*1024)throw new IOException("Файл не найден или превышает 64 МБ");
        String name=source.getFileName().toString(),lower=name.toLowerCase(Locale.ROOT);String ext=lower.substring(Math.max(0,lower.lastIndexOf('.')+1));
        if(!Set.of("ogg","wav","mp3","mp4").contains(ext))throw new IOException("Поддерживаются OGG, WAV, MP3 и MP4");
        Files.createDirectories(directory());String id=UUID.randomUUID().toString(),format=ext.equals("ogg")?"ogg":"wav";Path target=directory().resolve(id+"."+format),temp=directory().resolve(id+".tmp."+format);
        try{
            switch(ext){case"ogg"->Files.copy(source,temp,StandardCopyOption.REPLACE_EXISTING);case"mp3"->AudioImporter.mp3ToWav(source,temp);case"mp4"->AudioImporter.mp4ToWav(source,temp);case"wav"->AudioImporter.wavToWav(source,temp);}
            try(AudioStream stream=format.equals("ogg")?new JOrbisAudioStream(Files.newInputStream(temp)):new PcmAudioStream(temp)){
                int total=0;while(true){if(Thread.currentThread().isInterrupted())throw new IOException("Импорт отменён");var data=stream.read(32768);if(!data.hasRemaining())break;total+=data.remaining();if(total>24*1024*1024)throw new IOException("Слишком длинный звук: больше 24 МБ PCM");}if(total==0)throw new IOException("В файле нет звука");
            }
            Files.move(temp,target,StandardCopyOption.REPLACE_EXISTING);return new Imported(target.getFileName().toString(),name);
        }finally{Files.deleteIfExists(temp);}
    }
    public static SoundInstance selected(boolean kill,float volume,float pitch){var s=FreeVisualsClient.CONFIG;String name=kill?s.customKillSound:s.customHitSound;if(!name.matches("[a-f0-9-]{36}\\.(wav|ogg)")||!Files.isRegularFile(directory().resolve(name)))return null;return new ImportedSound(name.substring(0,36),volume,pitch);}
    public static Path forIdentifier(Identifier id){
        if(!id.getNamespace().equals("freevisuals")||!id.getPath().startsWith("sounds/user/"))return null;
        String name=id.getPath().substring("sounds/user/".length());if(!name.matches("[a-f0-9-]{36}\\.ogg"))return null;
        String stem=name.substring(0,36);Path ogg=directory().resolve(stem+".ogg");return Files.isRegularFile(ogg)?ogg:directory().resolve(stem+".wav");
    }
    private CustomSounds(){}
}
