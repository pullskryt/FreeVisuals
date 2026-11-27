package dev.freevisuals.client;

import net.minecraft.client.Minecraft;

/** Applies only on a module transition; the user's other video settings stay untouched. */
public final class PerformanceSettings {
    private static net.minecraft.server.level.ParticleStatus oldParticles;
    private static net.minecraft.client.CloudStatus oldClouds;
    private static boolean active;
    private static boolean previousVsync;
    private static int previousLimit;
    public static void tick(Minecraft client){
        if(client.getWindow()==null)return;
        var settings=FreeVisualsClient.CONFIG;
        if(settings.enabled("optParticles")){if(oldParticles==null){oldParticles=client.options.particles().get();if(oldParticles==net.minecraft.server.level.ParticleStatus.ALL)client.options.particles().set(net.minecraft.server.level.ParticleStatus.DECREASED);}}else if(oldParticles!=null){if(client.options.particles().get()==net.minecraft.server.level.ParticleStatus.DECREASED)client.options.particles().set(oldParticles);oldParticles=null;}
        if(settings.enabled("optFastClouds")){if(oldClouds==null){oldClouds=client.options.cloudStatus().get();client.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);}}else if(oldClouds!=null){if(client.options.cloudStatus().get()==net.minecraft.client.CloudStatus.OFF)client.options.cloudStatus().set(oldClouds);oldClouds=null;}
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
