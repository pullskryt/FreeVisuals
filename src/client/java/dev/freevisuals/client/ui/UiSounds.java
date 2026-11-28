package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
public final class UiSounds {
 private static long previous;
 private static void play(String name,float volume){Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("freevisuals",name)),1,volume));}
 public static void click(){var s=FreeVisualsClient.CONFIG;long now=System.nanoTime();if(s==null||!s.enabled("uiSounds")||now-previous<35_000_000L)return;previous=now;play(new String[]{"ui_tap","ui_click","ui_chime","ui_wood","ui_key","ui_snap","ui_coin"}[s.integer("uiClickStyle")],(float)s.value("uiVolume")/100);}
 public static void marker(){var s=FreeVisualsClient.CONFIG;if(s!=null&&s.enabled("uiSounds"))play("ui_chime",(float)s.value("uiVolume")/100);}
 public static void close(){var s=FreeVisualsClient.CONFIG;if(s!=null&&s.enabled("uiSounds")&&s.enabled("uiCloseSound"))play("ui_close",(float)s.value("uiVolume")/100);}
 private UiSounds(){}
}
