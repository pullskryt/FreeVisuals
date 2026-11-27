package dev.freevisuals.client.media;

import org.endlesssource.mediainterface.api.*;

/** Both OS adapters use this capability-checked transport path. */
public final class MusicTransport {
    public enum Command { PREVIOUS,TOGGLE,NEXT }
    public static boolean supported(MediaTransportControls controls,Command command){
        var caps=controls.getCapabilities();if(caps==null)return false;
        return switch(command){case PREVIOUS->caps.canPrevious();case NEXT->caps.canNext();case TOGGLE->controls.getPlaybackState()==PlaybackState.PLAYING?caps.canPause():caps.canPlay();};
    }
    public static boolean execute(MediaTransportControls controls,Command command){
        if(!supported(controls,command))return false;
        return switch(command){case PREVIOUS->controls.previous();case NEXT->controls.next();case TOGGLE->controls.togglePlayPause();};
    }
    private MusicTransport(){}
}
