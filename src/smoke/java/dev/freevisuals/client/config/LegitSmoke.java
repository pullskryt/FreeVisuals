package dev.freevisuals.client.config;
import dev.freevisuals.client.*;
import dev.freevisuals.client.online.CosmeticProfile;
import com.google.gson.*;
import java.util.*;
public final class LegitSmoke {
 private static int checks;
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
 public static void main(String[] args){
  check(Edition.LEGIT,"Wrong build identity");var s=Settings.detached();var json=s.snapshot();
  for(String key:Edition.EXCLUDED){s.set(key,1);check(!s.enabled(key),"Direct set restored "+key);json.getAsJsonObject("settings").addProperty(key,1);}
  var macros=new JsonArray();var macro=new JsonObject();macro.addProperty("id",UUID.randomUUID().toString());macro.addProperty("key",71);macro.addProperty("message","/home");macros.add(macro);json.add("chatBinds",macros);s.apply(json);
  check(s.chatBinds.isEmpty(),"Imported macro retained");
  var copy=Settings.detached();copy.apply(ConfigKey.decode(ConfigKey.encode(s)));
  for(String key:Edition.EXCLUDED){check(!s.enabled(key)&&!copy.enabled(key),"Imported preset restored "+key);}
  for(String page:List.of("effects","helpers","interface","theme"))for(var section:Modules.forPage(page))for(var module:section.modules())check(!Edition.EXCLUDED.contains(module.key()),"Excluded module in menu");
  check(!Freecam.active()&&!PearlBind.use(null)&&!Freelook.active(),"Stripped action available");
  check(ChatMacros.collect(List.of(ChatBind.create(71,"/home")),k->true,true,Long.MAX_VALUE).isEmpty(),"Macro implementation survived");
  var profile=CosmeticProfile.export(s);check(profile.get("legitEdition").getAsInt()==1,"Missing online identity");check(CosmeticProfile.decode(profile).legitBadge,"Online identity lost");
  profile.addProperty("legitEdition",1.5);boolean rejected=false;try{CosmeticProfile.decode(profile);}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"Invalid online identity accepted");
  System.out.println("LEGIT_OK checks="+checks+"; direct changes, imported configs, macros, stripped controls, menus and online edition");
 }
}
