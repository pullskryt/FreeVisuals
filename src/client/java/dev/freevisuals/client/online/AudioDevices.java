package dev.freevisuals.client.online;
import javax.sound.sampled.*;import java.util.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import com.google.gson.*;
/** Device enumeration never opens a microphone or playback line. */
public final class AudioDevices {
 public static final AudioFormat FORMAT=new AudioFormat(8000,16,1,true,false);
 public record Device(String id,String label,Mixer.Info info){}
 private final java.util.concurrent.ConcurrentHashMap<java.util.UUID,Integer> gains=new java.util.concurrent.ConcurrentHashMap<>();
 public int volume(java.util.UUID id){return gains.getOrDefault(id,100);}
 public void volume(java.util.UUID id,int percent){if(gains.size()>=128&&!gains.containsKey(id))gains.clear();gains.put(id,Math.clamp(percent,0,1000));save();}
 private final Path file;private volatile String input="",output="";private volatile List<Device> inputs=List.of(),outputs=List.of();
 public AudioDevices(Path file){this.file=file;if(file!=null)try{var d=JsonParser.parseString(Files.readString(file)).getAsJsonObject();input=d.get("input").getAsString();output=d.get("output").getAsString();if(d.has("gains"))for(var e:d.getAsJsonObject("gains").entrySet()){if(gains.size()==128)break;try{gains.put(java.util.UUID.fromString(e.getKey()),Math.clamp(e.getValue().getAsInt(),0,1000));}catch(RuntimeException ignored){}}}catch(Exception ignored){}refresh();}
 private static String id(Mixer.Info m){return m.getName()+"|"+m.getVendor()+"|"+m.getVersion()+"|"+m.getDescription();}
 public static List<Device> enumerate(boolean input){List<Device> result=new ArrayList<>();result.add(new Device("","По умолчанию",null));Class<? extends DataLine> type=input?TargetDataLine.class:SourceDataLine.class;for(var info:AudioSystem.getMixerInfo())try{if(AudioSystem.getMixer(info).isLineSupported(new DataLine.Info(type,FORMAT)))result.add(new Device(id(info),info.getName(),info));}catch(RuntimeException ignored){}return List.copyOf(result);}
 public void refresh(){inputs=enumerate(true);outputs=enumerate(false);}public List<Device> list(boolean mic){return mic?inputs:outputs;}public String selected(boolean mic){return mic?input:output;}
 public String label(boolean mic){String id=selected(mic);return list(mic).stream().filter(d->d.id.equals(id)).map(Device::label).findFirst().orElse("Устройство отключено · системное");}
 public void cycle(boolean mic,int step){var choices=list(mic);int index=0;for(int i=0;i<choices.size();i++)if(choices.get(i).id.equals(selected(mic)))index=i;select(mic,choices.get(Math.floorMod(index+step,choices.size())).id);}
 public void select(boolean mic,String id){if(mic)input=id;else output=id;save();}
 private synchronized void save(){if(file!=null)try{Files.createDirectories(file.getParent());var json=new JsonObject();json.addProperty("input",input);json.addProperty("output",output);var levels=new JsonObject();gains.forEach((id,level)->levels.addProperty(id.toString(),level));json.add("gains",levels);Path temp=file.resolveSibling(file.getFileName()+".tmp");Files.writeString(temp,json.toString(),StandardCharsets.UTF_8);try{Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}}catch(java.io.IOException error){throw new IllegalStateException("Не удалось сохранить аудиоустройства",error);}}
 public DataLine open(boolean mic)throws LineUnavailableException{Class<? extends DataLine> type=mic?TargetDataLine.class:SourceDataLine.class;String id=selected(mic);Mixer.Info info=list(mic).stream().filter(d->d.id.equals(id)).map(Device::info).filter(Objects::nonNull).findFirst().orElse(null);return info==null?(mic?AudioSystem.getTargetDataLine(FORMAT):AudioSystem.getSourceDataLine(FORMAT)):(DataLine)AudioSystem.getMixer(info).getLine(new DataLine.Info(type,FORMAT));}
}
