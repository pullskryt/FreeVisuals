package dev.freevisuals.client.effects;

import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class EffectSounds {
    private static long lastHit,lastKill;
    public static void trigger(boolean kill){var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("effectSounds")||!s.enabled(kill?"killSound":"hitSound"))return;long now=System.nanoTime();if(now-(kill?lastKill:lastHit)<(kill?250_000_000L:95_000_000L))return;if(kill)lastKill=now;else lastHit=now;play(kill);}
    public static void play(boolean kill){var s=FreeVisualsClient.CONFIG;float pitch=(float)s.value("effectPitch")/100,volume=(float)s.value("effectVolume")/100;int index=s.integer("soundPack");if(index==3){var imported=CustomSounds.selected(kill,volume,pitch);if(imported!=null){Minecraft.getInstance().getSoundManager().play(imported);return;}index=0;}String pack=new String[]{"glass","soft","arcade","glass","wood","coin","key","snap"}[index];var event=SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("freevisuals",(kill?"kill_":"hit_")+pack));Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event,pitch,volume));}
    private EffectSounds(){}
}
