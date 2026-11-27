package dev.freevisuals.client;

import net.minecraft.client.Minecraft;

/** Applies only on a module transition; the user's other video settings stay untouched. */
public final class PerformanceSettings {
    private static boolean active;
    private static boolean previousVsync;
    private static int previousLimit;
    public static void tick(Minecraft client){
        if(client.getWindow()==null)return;
        boolean enabled=FreeVisualsClient.CONFIG.enabled("uncappedFps");
        if(enabled==active)return;
        var options=client.options;
        if(enabled){
            previousVsync=options.enableVsync().get();previousLimit=options.framerateLimit().get();
            options.enableVsync().set(false);options.framerateLimit().set(260);
        }else{
            if(!options.enableVsync().get())options.enableVsync().set(previousVsync);
            if(options.framerateLimit().get()==260)options.framerateLimit().set(previousLimit);
        }
        active=enabled;
    }
    private PerformanceSettings(){}
}
