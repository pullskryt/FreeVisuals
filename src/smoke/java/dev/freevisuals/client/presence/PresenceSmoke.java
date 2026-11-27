package dev.freevisuals.client.presence;

import com.google.gson.*;
import dev.freevisuals.client.config.Settings;
import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** All service I/O is redirected to memory pipes: never opens Discord or publishes real activity. */
public final class PresenceSmoke {
    private static int checks;
    private static void check(boolean pass,String message){checks++;if(!pass)throw new AssertionError(message);}
    private static DiscordPresence.Frame json(int opcode,String body){return new DiscordPresence.Frame(opcode,body.getBytes(StandardCharsets.UTF_8));}
    public static void main(String[] args)throws Exception{
        check(DiscordPresence.validApplicationId("123456789012345678"),"Valid application ID");check(!DiscordPresence.validApplicationId("token.abc123"),"Token cannot be used as Application ID");check(!DiscordPresence.validApplicationId("123"),"Short ID rejected");check(DiscordPresence.validAsset("freevisuals"),"Default asset key");check(!DiscordPresence.validAsset("https://example.org/icon.png"),"Asset uses an uploaded key");
        var packet=json(1,"{\"text\":\"Крылья\"}");var bytes=new ByteArrayOutputStream();DiscordPresence.write(bytes,packet);check(bytes.toByteArray()[0]==1&&bytes.toByteArray()[1]==0,"Little-endian opcode");var decoded=DiscordPresence.read(new ByteArrayInputStream(bytes.toByteArray()));check(decoded.opcode()==1&&Arrays.equals(decoded.payload(),packet.payload()),"UTF-8 frame round trip");
        for(byte[] broken:new byte[][]{new byte[3],ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(1).putInt(-1).array(),ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(1).putInt(1_048_577).array()}){boolean rejected=false;try{DiscordPresence.read(new ByteArrayInputStream(broken));}catch(IOException expected){rejected=true;}check(rejected,"Malformed frame rejected");}
        var activity=DiscordPresence.activity(DiscordPresence.Scene.MULTIPLAYER,"freevisuals",42,1234,"nonce",false);String serialized=activity.toString();check(activity.getAsJsonObject("args").getAsJsonObject("activity").get("state").getAsString().equals("Мультиплеер"),"Generic multiplayer scene");check(!serialized.contains("server")&&!serialized.contains("username")&&!serialized.contains("party")&&!serialized.contains("secrets"),"No player or server identity");check(activity.getAsJsonObject("args").getAsJsonObject("activity").getAsJsonObject("timestamps").get("start").getAsLong()==1234,"Elapsed timestamp");
        var settings=new Settings(Files.createTempDirectory(Path.of(args[0]),"presence-config-"));check(!settings.enabled("discordPresence")&&settings.discordApplicationId.isEmpty(),"Presence is opt-in without a bundled ID");settings.discordApplicationId="123456789012345678";settings.discordAssetKey="freevisuals";settings.set("discordPresence",1);var snapshot=settings.snapshot();var loaded=new Settings(Path.of(args[0]).resolve("unused-presence"));loaded.apply(snapshot);check(loaded.enabled("discordPresence")&&loaded.discordApplicationId.equals(settings.discordApplicationId)&&loaded.discordAssetKey.equals("freevisuals"),"Presence settings round trip");snapshot.addProperty("discordApplicationId","bad");loaded.apply(snapshot);check(!loaded.enabled("discordPresence"),"Invalid configured ID stays disabled");
        PipedInputStream clientInput=new PipedInputStream(8192),serverInput=new PipedInputStream(8192);PipedOutputStream serverOutput=new PipedOutputStream(clientInput),clientOutput=new PipedOutputStream(serverInput);
        CountDownLatch published=new CountDownLatch(1),pong=new CountDownLatch(1),cleared=new CountDownLatch(1);AtomicReference<Throwable> failure=new AtomicReference<>();AtomicInteger connects=new AtomicInteger(),updates=new AtomicInteger();byte[] ping={1,0,(byte)255,4};
        Thread fake=Thread.ofVirtual().name("Presence fake server").start(()->{
            try{
                var hello=DiscordPresence.read(serverInput);check(hello.opcode()==0,"Handshake opcode");var payload=JsonParser.parseString(new String(hello.payload(),StandardCharsets.UTF_8)).getAsJsonObject();check(payload.get("v").getAsInt()==1&&payload.get("client_id").getAsString().equals("123456789012345678"),"Handshake version and ID");
                DiscordPresence.write(serverOutput,json(1,"{\"cmd\":\"DISPATCH\",\"evt\":\"READY\",\"data\":{}}"));
                while(true){var frame=DiscordPresence.read(serverInput);if(frame.opcode()==2)break;if(frame.opcode()==4){check(Arrays.equals(frame.payload(),ping),"PONG echoes raw PING payload");pong.countDown();continue;}if(frame.opcode()!=1)continue;var command=JsonParser.parseString(new String(frame.payload(),StandardCharsets.UTF_8)).getAsJsonObject();check(command.getAsJsonObject("args").has("activity"),"Wire activity field is preserved, including explicit null");if(command.getAsJsonObject("args").get("activity").isJsonNull()){cleared.countDown();continue;}updates.incrementAndGet();check(command.get("cmd").getAsString().equals("SET_ACTIVITY"),"Activity command after READY");published.countDown();DiscordPresence.write(serverOutput,json(1,"{\"cmd\":\"SET_ACTIVITY\",\"evt\":null,\"data\":{}}"));DiscordPresence.write(serverOutput,new DiscordPresence.Frame(3,ping));}
            }catch(Throwable error){if(!(error instanceof IOException&&cleared.getCount()==0))failure.set(error);}finally{try{serverOutput.close();serverInput.close();}catch(IOException ignored){}}
        });
        var transport=new DiscordPresence.Transport(){public InputStream input(){return clientInput;}public OutputStream output(){return clientOutput;}public void close()throws IOException{clientInput.close();clientOutput.close();}};
        try(var presence=new DiscordPresence(()->{connects.incrementAndGet();return transport;},42,1234)){
            presence.configure(true,"123456789012345678","freevisuals",DiscordPresence.Scene.MENU);check(published.await(3,TimeUnit.SECONDS),"Fake handshake and activity deadline");check(pong.await(2,TimeUnit.SECONDS),"Fake PING/PONG deadline");check(presence.status().equals("Активность FreeVisuals включена"),"Enabled status requires a Discord activity acknowledgement");presence.configure(false,"123456789012345678","freevisuals",DiscordPresence.Scene.MENU);check(cleared.await(2,TimeUnit.SECONDS),"Disable clears fake activity; fake failure="+failure.get()+"; status="+presence.status());
        }
        fake.join(1500);check(failure.get()==null,"Fake IPC error: "+failure.get());check(connects.get()==1&&updates.get()==1,"No duplicate connection/activity updates");System.out.println("PRESENCE_SMOKE_OK assertions="+checks+"; fake IPC only, handshake/READY/activity/PING/PONG/clear, bounded packets and saved opt-in settings");
    }
}
