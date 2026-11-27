package dev.freevisuals.client.effects;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;
public final class TotemEffects {
 public static void pop(Entity entity){var s=FreeVisualsClient.CONFIG;if(entity!=null&&s.enabled("totemEffect"))WorldEffects.spawn(WorldEffects.Kind.TOTEM,entity.position().add(0,entity.getBbHeight()*.55,0),s.value("totemLife")/1000,s.value("totemSize")/100,0);}
 public static boolean replacesSound(){var s=FreeVisualsClient.CONFIG;return s!=null&&s.enabled("totemEffect")&&s.enabled("totemSound");}
 public static void play(double x,double y,double z){var s=FreeVisualsClient.CONFIG;String file=s.customTotemSound;float volume=(float)s.value("totemVolume")/100;if(s.integer("totemSoundStyle")==2&&file.matches("[a-f0-9-]{36}\\.(ogg|wav)")&&java.nio.file.Files.isRegularFile(CustomSounds.directory().resolve(file))){Minecraft.getInstance().getSoundManager().play(new ImportedSound(file.substring(0,36),volume,1,x,y,z));return;}var event=SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("freevisuals",new String[]{"kill_glass","kill_soft","kill_glass","kill_coin","kill_wood","kill_snap","kill_key"}[s.integer("totemSoundStyle")]));Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(event,net.minecraft.sounds.SoundSource.PLAYERS,volume,1,net.minecraft.client.resources.sounds.SoundInstance.createUnseededRandom(),x,y,z));}
 private TotemEffects(){}
}
