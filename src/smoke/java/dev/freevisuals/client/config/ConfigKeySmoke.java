package dev.freevisuals.client.config;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.CRC32;

/** Full catalog round trips and malformed/untrusted input; no clipboard, server or game startup. */
public final class ConfigKeySmoke {
    private static int checks;
    private static void check(boolean pass,String message){checks++;if(!pass)throw new AssertionError(message);}
    private static String signed(String body){CRC32 crc=new CRC32();crc.update(body.getBytes(StandardCharsets.UTF_8));return body+"|#="+String.format(Locale.ROOT,"%08x",crc.getValue());}
    private static void reject(String key){boolean rejected=false;try{ConfigKey.decode(key);}catch(IllegalArgumentException e){rejected=true;}check(rejected,"Broken key accepted");}
    public static void main(String[] args)throws Exception{
        Set<String> letters=new HashSet<>(),options=new HashSet<>();
        for(var feature:ConfigKey.schema()){check(feature.letter().length()==1&&Character.isLetter(feature.letter().charAt(0)),"Feature must have exactly one letter");check(letters.add(feature.letter()),"Duplicate feature letter");for(var key:feature.options()){Catalog.find(key);check(options.add(key),"Duplicate option in key schema: "+key);}}
        Catalog.options().forEach(option->check(options.contains(option.key()),"Key omits option "+option.key()));
        Settings source=new Settings(Files.createTempDirectory(Path.of(args[0]),"config-key-source-")),destination=new Settings(Files.createTempDirectory(Path.of(args[0]),"config-key-destination-"));
        source.profile="Сиреневый неон";source.menuKey=344;source.freelookKey=342;source.zoomKey=67;source.watermarkKey=86;source.discordApplicationId="123456789012345678";source.discordAssetKey="freevisuals";
        source.chatBinds.add(ChatBind.create(71,"/home"));source.chatBinds.add(ChatBind.create(72,"Привет | FV1 #= {} \"звук\" 🐈"));
        source.customHitSound="aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee.ogg";source.customHitName="Мой удар";
        for(var element:HudElement.values())source.place(element,new HudPlacement(.43,.63,1.35,.5,1));
        Random random=new Random(5429);String key="";
        for(int iteration=0;iteration<40;iteration++){
            for(var option:Catalog.options().toList())source.set(option.key(),iteration==0?option.initial():iteration==1?option.min():iteration==2?option.max():option.min()+random.nextDouble()*(option.max()-option.min()));
            key=ConfigKey.encode(source);check(key.equals(ConfigKey.encode(source)),"Key is not deterministic");destination.apply(ConfigKey.decode(key));
            for(var option:Catalog.options().toList())check(Math.abs(source.value(option.key())-destination.value(option.key()))<.000001,"Setting changed on round trip: "+option.key());
            check(destination.chatBinds.equals(source.chatBinds),"Macros did not survive round trip");check(destination.profile.equals(source.profile),"Unicode profile name changed");check(destination.menuKey==344&&destination.freelookKey==342&&destination.zoomKey==67&&destination.watermarkKey==86,"Keys changed");check(destination.customHitSound.equals(source.customHitSound)&&destination.customHitName.equals(source.customHitName),"Custom audio parameters changed");
            for(var element:HudElement.values())check(destination.placement(element).equals(source.placement(element)),"HUD position/anchor/scale changed");
        }
        JsonObject previous=destination.snapshot();String body=key.substring(0,key.lastIndexOf("|#="));
        reject("");reject("FV2"+key.substring(3));reject(key.substring(0,key.length()-1));reject(key.replaceFirst("A=","A=1"));reject(signed(body+"|A=1"));reject(signed(body.replaceFirst("A=","!= " )));reject(signed(body.replaceFirst("A=[^|]+", "A=zzzzzzzzzzzzzzzzzzzz")));reject("X".repeat(ConfigKey.MAX_LENGTH+1));
        reject(signed(body.substring(0,body.indexOf("|~="))+"|~=not-base64!"));
        check(destination.snapshot().equals(previous),"Invalid key partially applied itself");check(ConfigKey.decode(" \n"+key.replace("|","|\n")+"\t ").has("settings"),"Wrapped clipboard key rejected");
        Path disk=Files.createTempDirectory(Path.of(args[0]),"config-key-disk-");Settings imported=new Settings(disk);imported.apply(ConfigKey.decode(key));imported.save();check(new Settings(disk).snapshot().equals(imported.snapshot()),"Imported key not persisted to disk");
        System.out.println("CONFIG_KEY_SMOKE_OK assertions="+checks+"; all feature parameters, Unicode, HUD, physical keys, macros, sounds, corruption and persistence; sample length="+key.length());
    }
}
