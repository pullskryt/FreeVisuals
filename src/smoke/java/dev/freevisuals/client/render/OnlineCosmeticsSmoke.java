package dev.freevisuals.client.render;
import com.google.gson.*;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.online.*;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
public final class OnlineCosmeticsSmoke {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
  var s=Settings.detached();s.set("cosmeticWings",1);s.set("wingsStyle",1);s.set("wingsSize",125);var exported=CosmeticProfile.export(s);var copy=CosmeticProfile.decode(exported);check(copy.enabled("cosmeticWings")&&copy.integer("wingsSize")==125,"Cosmetic profile lost settings");
  var malicious=exported.deepCopy();malicious.addProperty("wingsSize",999999);check(CosmeticProfile.decode(malicious).integer("wingsSize")==Catalog.find("wingsSize").max(),"Remote geometry size unbounded");malicious.addProperty("file","https://example.invalid/model");try{CosmeticProfile.decode(malicious);throw new AssertionError("Remote asset accepted");}catch(IllegalArgumentException expected){}
  UUID self=UUID.fromString("11111111-1111-3111-8111-111111111111"),peer=UUID.fromString("22222222-2222-3222-8222-222222222222");var registry=new JsonObject();registry.addProperty("schema",1);var players=new JsonArray();for(var uuid:List.of(self,peer)){var row=new JsonObject();row.addProperty("uuid",uuid.toString());row.add("cosmetics",exported);players.add(row);}registry.add("players",players);var decoded=CosmeticProfile.decodePlayers(registry,self,Set.of(self,peer));check(decoded.size()==1&&decoded.containsKey(peer)&&!decoded.containsKey(self),"Own profile is not ignored");
  check(OnlineService.validEndpoint("https://worker.example")&&OnlineService.validEndpoint("http://127.0.0.1:8788")&&!OnlineService.validEndpoint("http://external.example")&&!OnlineService.validEndpoint("https://user:password@worker.example"),"Endpoint validation");
  Path work=Path.of(args[0]),backend=Path.of(args[1]),temporary=Files.createTempDirectory(work,"online-e2e-");var processBuilder=new ProcessBuilder("node",backend.resolve("src/server.mjs").toString()).directory(backend.toFile()).redirectErrorStream(true);processBuilder.environment().put("PORT","0");processBuilder.environment().put("DATA_FILE",temporary.resolve("players.json").toString());Process server=processBuilder.start();
  try(var lines=server.inputReader();var a=new OnlineService(temporary.resolve("a"));var b=new OnlineService(temporary.resolve("b"))){
   String line=CompletableFuture.supplyAsync(()->{try{return lines.readLine();}catch(Exception e){throw new RuntimeException(e);}}).get(10,TimeUnit.SECONDS);check(line!=null&&line.contains("listening on "),"Local registry failed to start: "+line);int port=Integer.parseInt(line.substring(line.lastIndexOf(' ')+1));String base="http://127.0.0.1:"+port;
   a.endpoint(base);b.endpoint(base);a.configure(true,self,"LocalA",exported,List.of(self,peer));b.configure(true,peer,"LocalB",exported,List.of(self,peer));long limit=System.nanoTime()+TimeUnit.SECONDS.toNanos(19);
   while((a.profile(peer)==null||b.profile(self)==null)&&System.nanoTime()<limit)Thread.sleep(100);
   check(a.profile(peer)!=null&&b.profile(self)!=null,"Two real HTTP clients did not exchange cosmetics: "+a.status()+" / "+b.status());check(a.profile(self)==null&&b.profile(peer)==null,"Local client imported itself");
   FreeVisualsClient.CONFIG=s;s.set("online",1);FreeVisualsClient.ONLINE=a;var original=Component.literal("[VIP] LocalB");var badge=OnlineCosmetics.badge(original,peer);check(badge.getString().startsWith("\uE700 ")&&badge.getString().endsWith("[VIP] LocalB"),"Badge removed prefix or does not use native wing glyph");
   check(!s.snapshot().has("lease")&&!s.snapshot().has("endpoint"),"Private endpoint/lease entered shared configuration");a.configure(false,self,"LocalA",exported,List.of(peer));check(!a.present(peer),"Disabled online leaves foreign badges");
  }finally{FreeVisualsClient.ONLINE=null;server.destroy();if(!server.waitFor(5,TimeUnit.SECONDS))server.destroyForcibly();}
  System.out.println("ONLINE_COSMETICS_SMOKE_OK real two-client HTTP exchange, own UUID ignored, known model parameters only, bounds, native badge/prefix and local-only credentials; no Minecraft launch");
 }
}
