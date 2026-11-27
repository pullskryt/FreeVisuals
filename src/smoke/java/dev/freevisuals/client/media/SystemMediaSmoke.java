package dev.freevisuals.client.media;

import org.endlesssource.mediainterface.SystemMediaFactory;
import java.util.ServiceLoader;
import org.endlesssource.mediainterface.spi.PlatformMediaProvider;

/** Reads the real OS adapter without launching Minecraft or touching playback. */
public final class SystemMediaSmoke {
    public static void main(String[] args)throws Exception{
        int providers=0;for(var provider:ServiceLoader.load(PlatformMediaProvider.class)){System.out.println("MEDIA_PROVIDER "+provider.getClass().getName());providers++;}
        if(providers<2)throw new AssertionError("Windows/Linux provider missing");
        try(var media=SystemMediaFactory.createSystemInterface()){
            Thread.sleep(1800);System.out.println("SYSTEM_MEDIA_SMOKE_OK os="+System.getProperty("os.name")+" sessions="+media.getAllSessions().size()+" eventDriven="+media.isEventDrivenEnabled());
        }
        try(var service=new MusicService(java.nio.file.Files.createTempDirectory("freevisuals-media-smoke-"))){
            service.configure(true,false);Thread.sleep(2400);var snapshot=service.snapshot();
            System.out.println("MUSIC_SERVICE_SMOKE_OK trackPresent="+snapshot.present()+" titlePresent="+!snapshot.title().isBlank()+" positionAvailable="+snapshot.hasPosition()+" artworkDecoded="+(snapshot.cover()!=null));
            if(snapshot.present()&&snapshot.title().isBlank())throw new AssertionError("Media metadata was lost");
        }
    }
}
