package dev.freevisuals.client.online;

import com.google.gson.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import dev.freevisuals.client.config.Settings;

/** All registry IO stays on one daemon. The local lease and endpoint never enter shared presets. */
public final class OnlineService implements AutoCloseable {
    private record Snapshot(boolean enabled,UUID self,String name,JsonObject cosmetics,List<UUID> requested){}
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"FreeVisuals online cosmetics");t.setDaemon(true);return t;});
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
    public static final String DEFAULT_ENDPOINT="https://freevisuals-cosmetics.zhtelsh.workers.dev";
    private final Path file;private final String lease;
    private volatile String endpoint="",status="Онлайн выключен";
    private volatile Snapshot current=new Snapshot(false,null,"",new JsonObject(),List.of());
    private volatile Map<UUID,Settings> players=Map.of();private volatile long received;
    private volatile UUID accepted;private UUID sent;private String sentEndpoint="";private volatile long next;private volatile boolean closed;
    public OnlineService(Path directory){
        file=directory.resolve("online-service.json");String saved="";
        try{if(Files.isRegularFile(file)){var json=JsonParser.parseString(Files.readString(file)).getAsJsonObject();endpoint=validEndpoint(json.get("endpoint").getAsString())?json.get("endpoint").getAsString():"";saved=json.get("lease").getAsString();}}catch(Exception ignored){}
        if(!saved.matches("[a-f0-9]{64}")){byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);saved=HexFormat.of().formatHex(bytes);}lease=saved;
        worker.scheduleWithFixedDelay(this::poll,0,1,TimeUnit.SECONDS);
    }
    public static boolean validEndpoint(String value){if(value.isBlank())return true;try{var u=URI.create(value);return u.getHost()!=null&&u.getUserInfo()==null&&u.getQuery()==null&&u.getFragment()==null&&(u.getScheme().equals("https")||u.getScheme().equals("http")&&Set.of("127.0.0.1","localhost","::1").contains(u.getHost()));}catch(Exception e){return false;}}
    public synchronized void endpoint(String value)throws java.io.IOException{value=value.strip().replaceAll("/+$","");if(!validEndpoint(value))throw new IllegalArgumentException("Нужен HTTPS-адрес сервиса");endpoint=value;var data=new JsonObject();data.addProperty("endpoint",value);data.addProperty("lease",lease);Files.createDirectories(file.getParent());Path tmp=file.resolveSibling(file.getFileName()+".tmp");Files.writeString(tmp,data.toString(),StandardCharsets.UTF_8);try{Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}next=0;}
    public String endpoint(){return endpoint.isEmpty()?DEFAULT_ENDPOINT:endpoint;}public String status(){return status;}
    public void configure(boolean enabled,UUID self,String name,JsonObject cosmetics,List<UUID> requested){current=new Snapshot(enabled,self,name,cosmetics.deepCopy(),List.copyOf(requested.stream().filter(id->!id.equals(self)).limit(64).toList()));if(!enabled){players=Map.of();accepted=null;}}
    public boolean legit(UUID uuid){var p=profile(uuid);return uuid.equals(current.self)?dev.freevisuals.client.Edition.LEGIT:p!=null&&p.legitBadge;}
    public Settings profile(UUID uuid){return !current.enabled||System.nanoTime()-received>45_000_000_000L?null:players.get(uuid);}
    public boolean present(UUID uuid){return current.enabled&&(uuid.equals(accepted)||profile(uuid)!=null);}
    private JsonObject body(Snapshot s){var out=new JsonObject();var p=new JsonObject();p.addProperty("uuid",s.self.toString());p.addProperty("name",s.name);out.add("player",p);out.add("cosmetics",s.cosmetics);out.addProperty("lease",lease);return out;}
    private String request(String base,String path,String method,String body)throws Exception{
        var builder=HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(4)).header("Accept","application/json");
        if(method.equals("GET"))builder.GET();else builder.header("Content-Type","application/json").method(method,HttpRequest.BodyPublishers.ofString(body,StandardCharsets.UTF_8));
        var response=http.send(builder.build(),HttpResponse.BodyHandlers.ofInputStream());try(var input=response.body()){byte[] bytes=input.readNBytes(262145);if(bytes.length>262144)throw new java.io.IOException("Registry response too large");if(response.statusCode()!=200)throw new java.io.IOException("HTTP "+response.statusCode());return new String(bytes,StandardCharsets.UTF_8);}
    }
    private void leave(){if(sent!=null&&!sentEndpoint.isEmpty())try{var p=new JsonObject();var player=new JsonObject();player.addProperty("uuid",sent.toString());p.add("player",player);p.addProperty("lease",lease);request(sentEndpoint,"/v1/online","DELETE",p.toString());}catch(Exception ignored){}finally{sent=null;accepted=null;}}
    private void poll(){
        if(closed)return;var s=current;String base=endpoint();
        if(!s.enabled||s.self==null||base.isEmpty()){leave();players=Map.of();status=base.isEmpty()?"Укажи HTTPS-адрес сервиса · ПКМ":"Онлайн выключен";return;}
        long now=System.nanoTime();if(now<next)return;next=now+8_000_000_000L;
        try{
            if(sent!=null&&(!sent.equals(s.self)||!sentEndpoint.equals(base)))leave();
            request(base,"/v1/online","POST",body(s).toString());sent=s.self;sentEndpoint=base;accepted=s.self;
            String ids=s.requested.stream().map(UUID::toString).collect(java.util.stream.Collectors.joining(","));
            var decoded=CosmeticProfile.decodePlayers(JsonParser.parseString(request(base,"/players.json?ids="+ids,"GET",null)).getAsJsonObject(),s.self,new HashSet<>(s.requested));
            if(current.enabled&&Objects.equals(current.self,s.self)&&endpoint().equals(base)){players=decoded;received=System.nanoTime();status="Онлайн · игроков FreeVisuals рядом: "+players.size();}
        }catch(Exception e){if(System.nanoTime()-received>45_000_000_000L){players=Map.of();accepted=null;}status="Сервис недоступен · повтор через 8 с";}
    }
    @Override public void close(){closed=true;current=new Snapshot(false,null,"",new JsonObject(),List.of());players=Map.of();try{worker.execute(this::leave);}catch(RejectedExecutionException ignored){}worker.shutdown();}
}
