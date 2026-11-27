package dev.freevisuals.client.presence;

import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** Local Discord IPC v1 only. No token, OAuth request, server address or account name. */
public final class DiscordPresence implements AutoCloseable {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("FreeVisuals/Discord");
    public enum Scene { MENU,SINGLEPLAYER,MULTIPLAYER }
    public interface Transport extends AutoCloseable {InputStream input();OutputStream output();@Override void close()throws IOException;}
    @FunctionalInterface public interface Connector {Transport connect()throws IOException;}
    public record Frame(int opcode,byte[] payload){}
    private record Desired(boolean enabled,String application,String asset,Scene scene){}
    // Discord requires the explicit activity:null command when clearing Rich Presence.
    private static final Gson JSON=new GsonBuilder().serializeNulls().create();
    private static final int MAX_FRAME=1_048_576;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"FreeVisuals Discord supervisor");t.setDaemon(true);return t;});
    private final ExecutorService io=Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("FreeVisuals Discord IPC-",0).factory());
    private final Connector connector;
    private final long pid,started;
    private volatile Desired desired=new Desired(false,"","freevisuals",Scene.MENU);
    private volatile String status="Discord Presence выключен";
    private volatile boolean closed;
    private Future<Transport> connecting;
    private final AtomicReference<Transport> opening=new AtomicReference<>();
    private long connectStarted,retryAt,nextActivity,nonce;
    private Desired connectedSettings,lastPublished;
    private Connection connection;
    public DiscordPresence(){this(DiscordPresence::openLocal,ProcessHandle.current().pid(),System.currentTimeMillis()/1000);}
    /** Injectable connector supports a fully in-memory protocol test, never a real Discord session. */
    public DiscordPresence(Connector connector,long pid,long started){this.connector=Objects.requireNonNull(connector);this.pid=pid;this.started=started;worker.scheduleWithFixedDelay(this::pulseSafe,0,100,TimeUnit.MILLISECONDS);}
    public static boolean validApplicationId(String id){return id!=null&&id.matches("[1-9][0-9]{16,19}");}
    public static boolean validAsset(String asset){return asset!=null&&asset.matches("[a-z0-9_-]{1,128}");}
    public String status(){return status;}
    public void configure(boolean enabled,String application,String asset,Scene scene){
        if(closed)return;String id=application==null?"":application.strip(),key=asset==null?"freevisuals":asset.strip();
        desired=new Desired(enabled,id,validAsset(key)?key:"freevisuals",scene==null?Scene.MENU:scene);
    }
    private void pulseSafe(){try{pulse();}catch(Throwable error){LOG.warn("Discord Presence update failed",error);disconnect(false);status="Discord недоступен; повторим подключение";retryAt=System.nanoTime()+10_000_000_000L;}}
    private void pulse(){
        if(closed)return;Desired wanted=desired;long now=System.nanoTime();
        if(!wanted.enabled||!validApplicationId(wanted.application)){
            disconnect(true);status=wanted.enabled?"Укажи корректный Application ID":"Discord Presence выключен";return;
        }
        if(connection!=null&&!wanted.application.equals(connectedSettings.application)){disconnect(true);retryAt=0;}
        if(connection==null){
            if(connecting==null){if(now<retryAt)return;status="Подключение к Discord…";connectStarted=now;connecting=io.submit(()->{Transport transport=connector.connect();opening.set(transport);if(Thread.currentThread().isInterrupted()||closed){opening.compareAndSet(transport,null);closeLater(transport);throw new IOException("Discord IPC connect cancelled");}return transport;});return;}
            if(now-connectStarted>3_000_000_000L){cancelConnect();retryAt=now+10_000_000_000L;status="Discord не отвечает; повторим подключение";return;}
            if(!connecting.isDone())return;
            try{
                Transport transport=connecting.get();opening.compareAndSet(transport,null);connecting=null;connection=new Connection(transport,now);connectedSettings=wanted;lastPublished=null;nextActivity=0;
                connection.start();JsonObject hello=new JsonObject();hello.addProperty("v",1);hello.addProperty("client_id",wanted.application);connection.send(new Frame(0,bytes(hello)));
            }catch(Exception unavailable){connecting=null;retryAt=now+10_000_000_000L;status="Открой Discord — подключимся автоматически";return;}
        }
        Connection active=connection;
        for(Frame frame;(frame=active.incoming.poll())!=null;){
            active.received=now;
            if(frame.opcode==3){active.send(new Frame(4,frame.payload));continue;}
            if(frame.opcode==2){active.failed=true;break;}
            if(frame.opcode!=1)continue;
            JsonObject event=JsonParser.parseString(new String(frame.payload,StandardCharsets.UTF_8)).getAsJsonObject();String type=event.has("evt")&&!event.get("evt").isJsonNull()?event.get("evt").getAsString():"";
            if(type.equals("READY")){active.ready=true;status="Discord подключён";LOG.info("Discord IPC connected");}
            else if(type.equals("ERROR")){active.failed=true;String message=event.has("data")&&event.get("data").isJsonObject()&&event.getAsJsonObject("data").has("message")?event.getAsJsonObject("data").get("message").getAsString():"неизвестная ошибка";message=message.replaceAll("[\\p{Cntrl}]"," ");status="Discord: "+message.substring(0,Math.min(120,message.length()));LOG.warn("Discord rejected RPC command: {}",message);break;}
            else if(event.has("cmd")&&event.get("cmd").getAsString().equals("SET_ACTIVITY")){active.activitySentAt=0;status="Активность FreeVisuals включена";LOG.info("FreeVisuals activity acknowledged by Discord");}
        }
        if(active.failed||!active.ready&&now-active.created>7_000_000_000L||now-active.received>40_000_000_000L||active.writingSince!=0&&now-active.writingSince>3_000_000_000L||active.activitySentAt!=0&&now-active.activitySentAt>7_000_000_000L){if(!status.startsWith("Discord: "))status="Связь с Discord потеряна; переподключаемся";if(active.failure!=null)LOG.warn("Discord IPC connection lost",active.failure);else if(!active.failed)LOG.warn("Discord IPC response timed out");disconnect(false);retryAt=now+10_000_000_000L;return;}
        if(!active.ready)return;
        if(now>=nextActivity&&!wanted.equals(lastPublished)){
            active.send(new Frame(1,bytes(activity(wanted.scene,wanted.asset,pid,started,Long.toString(++nonce),false))));active.activitySentAt=now;lastPublished=wanted;nextActivity=now+5_000_000_000L;status="Обновляем активность Discord…";
        }
        if(now-active.pingAt>15_000_000_000L){active.pingAt=now;active.send(new Frame(3,"{}".getBytes(StandardCharsets.UTF_8)));}
    }
    private void disconnect(boolean clear){
        cancelConnect();
        Connection active=connection;connection=null;lastPublished=null;
        if(active==null)return;
        if(clear&&active.ready){active.send(new Frame(1,bytes(activity(Scene.MENU,"freevisuals",pid,started,Long.toString(++nonce),true))));active.send(new Frame(2,"{}".getBytes(StandardCharsets.UTF_8)));}
        else active.closeAsync();
        worker.schedule(active::closeAsync,250,TimeUnit.MILLISECONDS);
    }
    private void cancelConnect(){if(connecting!=null){connecting.cancel(true);connecting=null;}Transport transport=opening.getAndSet(null);if(transport!=null)closeLater(transport);}
    private static void closeLater(Transport transport){Thread.ofVirtual().name("FreeVisuals Discord close").start(()->{try{transport.close();}catch(IOException ignored){}});}
    @Override public void close(){
        if(closed)return;closed=true;status="Discord Presence выключен";
        worker.execute(()->{disconnect(true);worker.shutdown();io.shutdown();});
    }
    public static JsonObject activity(Scene scene,String asset,long pid,long started,String nonce,boolean clear){
        JsonObject command=new JsonObject(),args=new JsonObject();command.addProperty("cmd","SET_ACTIVITY");command.addProperty("nonce",nonce);args.addProperty("pid",pid);
        if(clear)args.add("activity",JsonNull.INSTANCE);
        else{
            JsonObject activity=new JsonObject(),timestamps=new JsonObject(),assets=new JsonObject();activity.addProperty("details","FreeVisuals · Alpha");
            activity.addProperty("state",switch(scene){case MENU->"В главном меню";case SINGLEPLAYER->"Одиночная игра";case MULTIPLAYER->"Мультиплеер";});
            timestamps.addProperty("start",started);activity.add("timestamps",timestamps);assets.addProperty("large_image",validAsset(asset)?asset:"freevisuals");assets.addProperty("large_text","FreeVisuals — свобода в деталях");activity.add("assets",assets);activity.addProperty("instance",false);args.add("activity",activity);
        }
        command.add("args",args);return command;
    }
    private final class Connection {
        private final Transport transport;
        private final BlockingQueue<Frame> outgoing=new LinkedBlockingQueue<>(16);
        private final ConcurrentLinkedQueue<Frame> incoming=new ConcurrentLinkedQueue<>();
        private final long created;
        private volatile long received,pingAt,writingSince,activitySentAt;
        private volatile Throwable failure;
        private volatile boolean ready,failed,stopped;
        Connection(Transport transport,long now){this.transport=transport;created=received=pingAt=now;}
        void start(){
            io.execute(()->{try{while(!stopped){Frame frame=read(transport.input());if(incoming.size()>64)throw new IOException("IPC queue limit");incoming.add(frame);}}catch(IOException|RuntimeException error){if(!stopped){failure=error;failed=true;}}});
            io.execute(()->{try{while(!stopped){Frame frame=outgoing.take();writingSince=System.nanoTime();write(transport.output(),frame);writingSince=0;if(frame.opcode==2){closeAsync();break;}}}catch(IOException|InterruptedException|RuntimeException error){if(!stopped){failure=error;failed=true;}}});
        }
        void send(Frame frame){if(!stopped&&!outgoing.offer(frame))failed=true;}
        void closeAsync(){if(stopped)return;stopped=true;closeLater(transport);outgoing.offer(new Frame(2,new byte[0]));}
    }
    private static byte[] bytes(JsonObject object){return JSON.toJson(object).getBytes(StandardCharsets.UTF_8);}
    public static void write(OutputStream output,Frame frame)throws IOException{
        if(frame.opcode<0||frame.opcode>4||frame.payload.length>MAX_FRAME)throw new IOException("Invalid Discord IPC frame");
        output.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(frame.opcode).putInt(frame.payload.length).array());output.write(frame.payload);output.flush();
    }
    public static Frame read(InputStream input)throws IOException{
        byte[] header=input.readNBytes(8);if(header.length!=8)throw new EOFException("Discord IPC header ended");ByteBuffer buffer=ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);int opcode=buffer.getInt(),size=buffer.getInt();
        if(opcode<0||opcode>4||size<0||size>MAX_FRAME)throw new IOException("Invalid Discord IPC frame");byte[] body=input.readNBytes(size);if(body.length!=size)throw new EOFException("Discord IPC payload ended");return new Frame(opcode,body);
    }
    private static Transport openLocal()throws IOException{
        if(System.getProperty("os.name","").toLowerCase(Locale.ROOT).contains("win")){
            for(int n=0;n<10;n++)try{
                return WindowsDiscordPipe.open("\\\\?\\pipe\\discord-ipc-"+n);
            }catch(IOException ignored){}
        }else{
            LinkedHashSet<Path> roots=new LinkedHashSet<>();for(String key:new String[]{"XDG_RUNTIME_DIR","TMPDIR","TMP","TEMP"}){String value=System.getenv(key);if(value!=null&&!value.isBlank())roots.add(Path.of(value));}roots.add(Path.of("/tmp"));
            for(Path root:roots)for(int n=0;n<10;n++){
                Path endpoint=root.resolve("discord-ipc-"+n);if(!Files.exists(endpoint))continue;SocketChannel channel=null;
                try{
                    channel=SocketChannel.open(StandardProtocolFamily.UNIX);channel.configureBlocking(false);channel.connect(UnixDomainSocketAddress.of(endpoint));long deadline=System.nanoTime()+300_000_000L;
                    while(!channel.finishConnect()){if(Thread.currentThread().isInterrupted()||System.nanoTime()>deadline)throw new IOException("Discord IPC connect timeout");try{Thread.sleep(5);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}}
                    channel.configureBlocking(true);SocketChannel socket=channel;
                    return new Transport(){private final InputStream input=new InputStream(){public int read()throws IOException{byte[] b=new byte[1];int n=read(b,0,1);return n<0?-1:b[0]&255;}public int read(byte[] b,int off,int len)throws IOException{return socket.read(ByteBuffer.wrap(b,off,len));}};private final OutputStream output=new OutputStream(){public void write(int value)throws IOException{write(new byte[]{(byte)value},0,1);}public void write(byte[] b,int off,int len)throws IOException{ByteBuffer bytes=ByteBuffer.wrap(b,off,len);while(bytes.hasRemaining())socket.write(bytes);}};public InputStream input(){return input;}public OutputStream output(){return output;}public void close()throws IOException{socket.close();}};
                }catch(IOException|UnsupportedOperationException e){if(channel!=null)try{channel.close();}catch(IOException ignored){}}
            }
        }
        throw new IOException("Discord IPC endpoint not found");
    }
}
