package dev.freevisuals.client.media;

import com.google.gson.*;
import org.endlesssource.mediainterface.SystemMediaFactory;
import org.endlesssource.mediainterface.api.*;
import org.slf4j.LoggerFactory;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/** OS access and all file/network/decode work stay off Minecraft's render thread. */
public final class MusicService implements AutoCloseable {
    public record Cover(String id,int width,int height,int[] argb) {}
    public record Snapshot(String key,String title,String artist,String app,long position,long duration,
                           boolean hasPosition,boolean playing,long sampledAt,Cover cover,Lyrics lyrics,String status) {
        public boolean present(){return !key.isEmpty();}
        public long positionAt(long now){return Math.clamp(position+(playing&&hasPosition?Math.max(0,now-sampledAt)/1_000_000:0),0,duration>0?duration:Long.MAX_VALUE);}
        public static Snapshot empty(String status){return new Snapshot("","Music Player","Системный плеер","",0,0,false,false,System.nanoTime(),null,Lyrics.EMPTY,status);}
    }
    public record Controls(String session,String track,boolean previous,boolean toggle,boolean next){
        public boolean supported(MusicTransport.Command command){return switch(command){case PREVIOUS->previous;case TOGGLE->toggle;case NEXT->next;};}
        public static Controls empty(){return new Controls("","",false,false,false);}
    }
    private volatile Controls controls=Controls.empty();
    private volatile String controlStatus="Открой чат, чтобы нажать кнопки плеера";
    private long lastCommand;
    public Controls controls(){return controls;}
    public String controlStatus(){return controlStatus;}
    public synchronized boolean command(MusicTransport.Command command){
        var selected=controls;long now=System.nanoTime();
        if(command==null||closed||!enabled||!snapshot.present()||!selected.track.equals(snapshot.key())||!selected.supported(command)||now-lastCommand<180_000_000L)return false;
        lastCommand=now;
        try{worker.execute(()->{
            if(closed||!enabled||media==null||!selected.track.equals(snapshot.key())||!selected.session.equals(controls.session))return;
            try{
                var session=media.getAllSessions().stream().filter(it->selected.session.equals(it.getSessionId())).findFirst().orElse(null);
                if(session==null){controlStatus="Плеер больше недоступен";return;}
                boolean accepted=MusicTransport.execute(session.getControls(),command);
                controlStatus=accepted?"Команда передана системному плееру":"Плеер не поддерживает эту команду";
                poll();
            }catch(Throwable error){controlStatus="Не удалось управлять плеером";LoggerFactory.getLogger("FreeVisuals").debug("Media transport unavailable",error);}
        });return true;}catch(RejectedExecutionException ignored){return false;}
    }
    private record Assets(String key,Cover cover,Lyrics lyrics,String status) {}
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->daemon(r,"FreeVisuals media"));
    private final ExecutorService files=Executors.newSingleThreadExecutor(r->daemon(r,"FreeVisuals lyrics/artwork"));
    private final Path directory;
    private volatile boolean enabled,onlineLyrics=true,closed;
    private volatile Snapshot snapshot=Snapshot.empty("Включи Music Player или In World Music Text");
    private volatile Assets assets=new Assets("",null,Lyrics.EMPTY,"");
    private volatile String requested="";
    private SystemMediaInterface media;
    private long retryAt,networkRetryAt,lastRequestAt;
    private boolean warned;
    public MusicService(Path directory){this.directory=directory;worker.scheduleWithFixedDelay(this::poll,0,100,TimeUnit.MILLISECONDS);}
    private static Thread daemon(Runnable r,String name){Thread t=new Thread(r,name);t.setDaemon(true);return t;}
    public void configure(boolean enabled,boolean onlineLyrics){this.enabled=enabled;this.onlineLyrics=onlineLyrics;}
    public Snapshot snapshot(){return snapshot;}
    private void poll(){
        if(closed)return;
        try{
            if(!enabled){controls=Controls.empty();if(media!=null){media.close();media=null;}snapshot=Snapshot.empty("Включи Music Player или In World Music Text");requested="";return;}
            if(media==null){if(System.nanoTime()<retryAt)return;media=SystemMediaFactory.createSystemInterface();warned=false;}
            // Prefer the OS-selected player; if it is paused, prefer a playing session.
            MediaSession session=media.getActiveSession().orElse(null);
            if(session==null||session.getControls().getPlaybackState()!=PlaybackState.PLAYING)
                session=media.getAllSessions().stream().filter(s->s.getControls().getPlaybackState()==PlaybackState.PLAYING).findFirst().orElse(session);
            if(session==null){controls=Controls.empty();snapshot=Snapshot.empty("Запусти музыку в системном плеере");requested="";return;}
            NowPlaying now=session.getNowPlaying().orElse(null);
            if(now==null||now.getTitle().orElse("").isBlank()){controls=Controls.empty();snapshot=Snapshot.empty("Плеер не передаёт название трека");requested="";return;}
            String title=now.getTitle().orElse(""),artist=now.getArtist().orElse("Неизвестный исполнитель"),album=now.getAlbum().orElse("");
            long duration=now.getDuration().orElse(Duration.ZERO).toMillis();String key=trackKey(title,artist,album,duration);
            String artwork=now.getArtwork().orElse("");
            String request=key+":"+onlineLyrics+":"+artwork.hashCode();
            if(!request.equals(requested)){
                requested=request;boolean online=onlineLyrics;String token=request;
                Assets old=assets;assets=new Assets(key,old.key.equals(key)?old.cover:null,old.key.equals(key)?old.lyrics:Lyrics.EMPTY,"Загрузка текста…");
                files.submit(()->loadAssets(token,key,title,artist,album,duration,artwork,online));
            }
            Assets loaded=assets;boolean matching=loaded.key.equals(key);
            var transport=session.getControls();
            controls=new Controls(session.getSessionId(),key,MusicTransport.supported(transport,MusicTransport.Command.PREVIOUS),MusicTransport.supported(transport,MusicTransport.Command.TOGGLE),MusicTransport.supported(transport,MusicTransport.Command.NEXT));
            snapshot=new Snapshot(key,title,artist,session.getApplicationName(),now.getPosition().orElse(Duration.ZERO).toMillis(),duration,now.getPosition().isPresent(),session.getControls().getPlaybackState()==PlaybackState.PLAYING,System.nanoTime(),matching?loaded.cover:null,matching?loaded.lyrics:Lyrics.EMPTY,matching?loaded.status:"Загрузка текста…");
        }catch(Throwable e){
            controls=Controls.empty();snapshot=Snapshot.empty("Системный плеер недоступен");retryAt=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
            if(!warned){LoggerFactory.getLogger("FreeVisuals").warn("System media unavailable; retrying in background",e);warned=true;}
            if(media!=null)try{media.close();}catch(Throwable ignored){}media=null;
        }
    }
    private void loadAssets(String token,String key,String title,String artist,String album,long duration,String artwork,boolean online){
        if(!current(token))return;
        Cover cover=null;try{cover=decodeCover(key+":"+artwork.hashCode(),artwork);}catch(Exception e){LoggerFactory.getLogger("FreeVisuals").debug("Album artwork unavailable",e);}
        if(!current(token))return;
        assets=new Assets(key,cover,Lyrics.EMPTY,"Загрузка текста…");
        Lyrics lyrics=Lyrics.EMPTY;String status=online?"Текст не найден":"Локальный LRC не найден";
        try{
            Path folder=directory.resolve("lyrics");Files.createDirectories(folder);
            Path local=folder.resolve(localFileName(artist,title));
            if(Files.isRegularFile(local)){lyrics=Lyrics.parse(readLimited(Files.newInputStream(local),1_048_576));status="Локальный LRC";}
            else if(online){
                Path cache=directory.resolve("lyrics-cache").resolve(key+".json");String json=null;
                if(Files.isRegularFile(cache)&&System.currentTimeMillis()-Files.getLastModifiedTime(cache).toMillis()<TimeUnit.DAYS.toMillis(7))json=Files.readString(cache);
                if(json==null&&System.currentTimeMillis()>=networkRetryAt){
                    long delay=lastRequestAt+500-System.currentTimeMillis();if(delay>0)Thread.sleep(delay);
                    if(!current(token))return;
                    String query="track_name="+enc(title)+"&artist_name="+enc(artist)+(album.isBlank()?"":"&album_name="+enc(album))+(duration>0?"&duration="+Math.round(duration/1000.0):"");
                    HttpURLConnection con=(HttpURLConnection)URI.create("https://lrclib.net/api/get?"+query).toURL().openConnection();
                    con.setConnectTimeout(4000);con.setReadTimeout(5000);con.setRequestProperty("User-Agent","FreeVisuals/0.6.2 (Minecraft Fabric system media HUD)");lastRequestAt=System.currentTimeMillis();
                    try{
                        int code=con.getResponseCode();
                        if(code==200)json=readLimited(con.getInputStream(),1_048_576);
                        else if(code==404)json="{}";
                        else{long retry=60_000;try{retry=Math.max(60_000,Long.parseLong(con.getHeaderField("Retry-After"))*1000);}catch(Exception ignored){}networkRetryAt=System.currentTimeMillis()+Math.min(retry,3_600_000);status="LRCLIB временно недоступен";}
                    }finally{con.disconnect();}
                    if(json!=null){Files.createDirectories(cache.getParent());Files.writeString(cache,json);}
                }
                if(json!=null){JsonObject data=JsonParser.parseString(json).getAsJsonObject();if(data.has("syncedLyrics")&&!data.get("syncedLyrics").isJsonNull())lyrics=Lyrics.parse(data.get("syncedLyrics").getAsString());if(data.has("instrumental")&&data.get("instrumental").getAsBoolean())status="Инструментальный трек";else if(!lyrics.lines().isEmpty())status="LRCLIB";else if(data.has("plainLyrics")&&!data.get("plainLyrics").isJsonNull())status="У текста нет таймкодов";}
            }
        }catch(InterruptedException e){Thread.currentThread().interrupt();return;}catch(Exception e){status="Текст временно недоступен";LoggerFactory.getLogger("FreeVisuals").debug("Lyrics unavailable",e);}
        if(current(token))assets=new Assets(key,cover,lyrics,status);
    }
    private boolean current(String token){return !closed&&enabled&&requested.equals(token);}
    public static String localFileName(String artist,String title){String s=(artist+" - "+title).replaceAll("[\\p{Cntrl}<>:\"/\\\\|?*]","_");return s.substring(0,Math.min(160,s.length()))+".lrc";}
    private static String enc(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
    public static String trackKey(String title,String artist,String album,long duration){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((title+"\n"+artist+"\n"+album+"\n"+duration).getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
    private static String readLimited(InputStream in,int limit)throws IOException{try(in){byte[] b=in.readNBytes(limit+1);if(b.length>limit)throw new IOException("Media response too large");return new String(b,StandardCharsets.UTF_8);}}
    public static Cover decodeCover(String id,String value)throws IOException{
        if(value==null||value.isBlank())return null;byte[] data;int limit=8*1024*1024;
        if(value.length()>limit*2)return null;
        if(value.startsWith("http://")||value.startsWith("https://")){
            URLConnection c=URI.create(value).toURL().openConnection();c.setConnectTimeout(3000);c.setReadTimeout(4000);try(InputStream in=c.getInputStream()){data=in.readNBytes(limit+1);}
        }else if(value.startsWith("file:")){try(InputStream in=Files.newInputStream(Path.of(URI.create(value)))){data=in.readNBytes(limit+1);}}
        else if(value.startsWith("data:")){int comma=value.indexOf(',');if(comma<0)return null;data=Base64.getDecoder().decode(value.substring(comma+1));}
        else{Path path=null;try{if(value.length()<2048)path=Path.of(value);}catch(Exception ignored){}if(path!=null&&Files.isRegularFile(path)){try(InputStream in=Files.newInputStream(path)){data=in.readNBytes(limit+1);}}else data=Base64.getDecoder().decode(value);}
        if(data.length>limit)return null;
        // Inspect dimensions before allocating a potentially huge decoded image.
        BufferedImage image;try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(data))){var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())return null;var reader=readers.next();try{reader.setInput(input);int w=reader.getWidth(0),h=reader.getHeight(0);if(w<=0||h<=0||(long)w*h>16_000_000)return null;image=reader.read(0);}finally{reader.dispose();}}
        int side=Math.min(256,Math.min(image.getWidth(),image.getHeight()));BufferedImage square=new BufferedImage(side,side,BufferedImage.TYPE_INT_ARGB);var g=square.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);int crop=Math.min(image.getWidth(),image.getHeight()),sx=(image.getWidth()-crop)/2,sy=(image.getHeight()-crop)/2;g.drawImage(image,0,0,side,side,sx,sy,sx+crop,sy+crop,null);g.dispose();return new Cover(id,side,side,square.getRGB(0,0,side,side,null,0,side));
    }
    @Override public void close(){controls=Controls.empty();closed=true;enabled=false;files.shutdownNow();worker.execute(()->{if(media!=null)try{media.close();}catch(Throwable ignored){}});worker.shutdown();snapshot=Snapshot.empty("");}
}
