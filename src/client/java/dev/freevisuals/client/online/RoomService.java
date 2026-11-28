package dev.freevisuals.client.online;

import com.google.gson.*;
import java.net.*;import java.net.http.*;import java.nio.*;import java.time.Duration;import java.util.*;import java.util.concurrent.*;
import javax.sound.sampled.*;

/** Explicit room membership and opt-in push-to-talk. Audio never touches the render thread. */
public final class RoomService implements AutoCloseable {
 public record Member(UUID id,String name,boolean pvp,boolean voice,String world){}
 public record Mark(UUID id,String name,String world,double x,double y,double z,long born){}
 private final String base;
 public RoomService(){this(OnlineService.DEFAULT_ENDPOINT.replace("https:","wss:"));}
 RoomService(String base){this.base=base;}
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
 private volatile WebSocket socket;private volatile long generation;private volatile String code="",status="Не в комнате",world="";
 private volatile List<Member> members=List.of();private final ConcurrentHashMap<UUID,Mark> marks=new ConcurrentHashMap<>();
 private volatile boolean pvp,voice,muted,talking;private volatile UUID self;private volatile VoiceAudio audio;
 public String status(){return status;}public String code(){return code;}public List<Member> members(){return members;}
 public List<Mark> marks(){long now=System.nanoTime();marks.values().removeIf(m->now-m.born()>120_000_000_000L);return List.copyOf(marks.values());}
 public boolean connected(){return socket!=null;}public boolean pvp(){return pvp;}public boolean voice(){return voice;}public boolean muted(){return muted;}
 public boolean blocks(UUID id){return connected()&&members.stream().anyMatch(m->m.id.equals(id)&&(!pvp||!m.pvp)&&m.world.equals(world));}
 public void join(String requested,UUID id,String name){
  leave();String next=requested.strip().toUpperCase(Locale.ROOT);if(!next.matches("[A-F0-9]{32}")){status="Нужен код из 32 символов";return;}
  self=id;code=next;status="Подключение…";long ticket=++generation;
  URI uri=URI.create(base+"/room/"+next+"?uuid="+id+"&name="+URLEncoder.encode(name,java.nio.charset.StandardCharsets.UTF_8));
  http.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(6)).buildAsync(uri,new WebSocket.Listener(){
   private final StringBuilder text=new StringBuilder();private final java.io.ByteArrayOutputStream binary=new java.io.ByteArrayOutputStream();
   public void onOpen(WebSocket ws){if(ticket!=generation){ws.abort();return;}socket=ws;status="В комнате";settings();ws.request(1);}
   public CompletionStage<?> onText(WebSocket ws,CharSequence value,boolean last){if(ticket==generation){if(text.length()+value.length()>16384){ws.abort();return null;}text.append(value);if(last){try{receive(JsonParser.parseString(text.toString()).getAsJsonObject());}catch(RuntimeException ignored){}text.setLength(0);}}ws.request(1);return null;}
   public CompletionStage<?> onBinary(WebSocket ws,ByteBuffer data,boolean last){if(ticket==generation){if(binary.size()+data.remaining()>336){ws.abort();return null;}byte[] b=new byte[data.remaining()];data.get(b);binary.writeBytes(b);if(last){byte[] frame=binary.toByteArray();binary.reset();VoiceAudio a=audio;if(a!=null&&voice)a.receive(frame);}}ws.request(1);return null;}
   public CompletionStage<?> onClose(WebSocket ws,int n,String why){if(ticket==generation){socket=null;members=List.of();marks.clear();voice(false);status="Соединение закрыто · войди снова";}return null;}
   public void onError(WebSocket ws,Throwable error){if(ticket==generation){socket=null;members=List.of();marks.clear();voice(false);status="Не удалось подключиться · повтори вход";}}
  }).exceptionally(error->{if(ticket==generation)status="Не удалось подключиться · повтори вход";return null;});
 }
 public void create(UUID id,String name){join(UUID.randomUUID().toString().replace("-",""),id,name);}
 private void receive(JsonObject d){switch(d.get("type").getAsString()){
  case "members"->{var list=new ArrayList<Member>();for(var e:d.getAsJsonArray("members")){var m=e.getAsJsonObject();list.add(new Member(UUID.fromString(m.get("id").getAsString()),m.get("name").getAsString(),m.get("pvp").getAsBoolean(),m.get("voice").getAsBoolean(),m.get("world").getAsString()));if(list.size()==16)break;}members=List.copyOf(list);}
  case "mark"->{UUID id=UUID.fromString(d.get("id").getAsString());marks.put(id,new Mark(id,d.get("name").getAsString(),d.get("world").getAsString(),d.get("x").getAsDouble(),d.get("y").getAsDouble(),d.get("z").getAsDouble(),System.nanoTime()));}
 }}
 private void send(JsonObject d){var ws=socket;if(ws!=null)ws.sendText(d.toString(),true).exceptionally(e->null);}
 private void settings(){var d=new JsonObject();d.addProperty("type","settings");d.addProperty("pvp",pvp);d.addProperty("voice",voice);d.addProperty("world",world);send(d);}
 public void world(String value){if(!world.equals(value)){world=value;marks.clear();settings();}}
 public void pvp(boolean value){pvp=value;settings();}
 public void mute(boolean value){muted=value;}public void talking(boolean value){talking=value;}
 public void voice(boolean value){voice=value&&connected();if(!voice){var a=audio;audio=null;if(a!=null)a.close();}else if(audio==null){audio=new VoiceAudio();audio.start();}settings();}
 public void mark(double x,double y,double z){if(!connected()||world.isEmpty())return;var d=new JsonObject();d.addProperty("type","mark");d.addProperty("x",x);d.addProperty("y",y);d.addProperty("z",z);send(d);}
 public void leave(){generation++;var ws=socket;socket=null;if(ws!=null)ws.sendClose(1000,"Left room").exceptionally(e->null);voice(false);members=List.of();marks.clear();code="";status="Не в комнате";pvp=false;talking=false;}
 public void close(){leave();}
 private final class VoiceAudio implements AutoCloseable {
  private final AudioFormat format=new AudioFormat(8000,16,1,true,false);
  private volatile boolean running=true;private volatile TargetDataLine mic;private volatile SourceDataLine output;
  private final ConcurrentHashMap<UUID,ArrayBlockingQueue<byte[]>> queues=new ConcurrentHashMap<>();
  void start(){Thread t=new Thread(this::capture,"FreeVisuals microphone");t.setDaemon(true);t.start();Thread s=new Thread(this::play,"FreeVisuals room audio");s.setDaemon(true);s.start();}
  void receive(byte[] frame){if(frame.length!=336)return;var b=ByteBuffer.wrap(frame);UUID id=new UUID(b.getLong(),b.getLong());if(id.equals(self)||members.stream().noneMatch(m->m.id.equals(id)))return;byte[] pcm=Arrays.copyOfRange(frame,16,336);var q=queues.computeIfAbsent(id,k->new ArrayBlockingQueue<>(6));if(!q.offer(pcm)){q.poll();q.offer(pcm);}}
  void capture(){try{mic=AudioSystem.getTargetDataLine(format);mic.open(format,3200);mic.start();byte[] pcm=new byte[320];while(running){int n=0;while(running&&n<320){int got=mic.read(pcm,n,320-n);if(got<1)break;n+=got;}if(!running)break;var ws=socket;if(n==320&&voice&&!muted&&talking&&ws!=null)ws.sendBinary(ByteBuffer.wrap(pcm.clone()),true).get(2,TimeUnit.SECONDS);}}catch(Exception e){if(running){muted=true;status="Микрофон недоступен · проверь разрешения";}}finally{var m=mic;if(m!=null)m.close();}}
  void play(){try{output=AudioSystem.getSourceDataLine(format);output.open(format,3200);output.start();while(running){int[] sum=new int[160];for(var entry:queues.entrySet()){if(members.stream().noneMatch(m->m.id.equals(entry.getKey()))){queues.remove(entry.getKey());continue;}byte[] frame=entry.getValue().poll();if(frame==null)continue;var b=ByteBuffer.wrap(frame).order(ByteOrder.LITTLE_ENDIAN);for(int i=0;i<160;i++)sum[i]+=b.getShort();}var out=ByteBuffer.allocate(320).order(ByteOrder.LITTLE_ENDIAN);for(int v:sum)out.putShort((short)Math.clamp(v,-32768,32767));output.write(out.array(),0,320);}}catch(Exception e){if(running)status="Аудиовыход недоступен";}finally{var o=output;if(o!=null)o.close();}}
  public void close(){running=false;var m=mic;if(m!=null){m.stop();m.close();}var o=output;if(o!=null){o.stop();o.close();}queues.clear();}
 }
}
