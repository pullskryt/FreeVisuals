package dev.freevisuals.client.online;

import com.google.gson.*;
import dev.freevisuals.client.config.*;
import java.util.*;

/** Only predefined wearable models/settings are accepted; no URLs, files, or executable content. */
public final class CosmeticProfile {
    public static final List<String> KEYS=List.of("roosterHat","chinaHat","hatRadius","hatHeight","hatOpacity","hatAccent","hatColor","hatOutline","cosmeticWind","windStrength","cosmeticWings","wingsStyle","wingsAccent","wingsColor","wingsSecondary","wingsSize","wingsMotion","wingsOpacity","wingsGlow","cosmeticMantle","mantleStyle","mantleColor","mantleAccent","mantleTrim","mantleLength","mantleMotion","mantleCollision","cosmeticHeadpiece","headHalo","headHorns","headCrown","headpieceStyle","headpieceColor","headpieceAccent","headpieceSize","headpieceOffset","headpieceMotion","accentColor");
    public static JsonObject export(Settings s){var out=new JsonObject();for(var key:KEYS)out.addProperty(key,key.equals("accentColor")?s.accent():key.equals("legitEdition")?(dev.freevisuals.client.Edition.LEGIT?1:0):s.value(key));if(dev.freevisuals.client.Edition.LEGIT)out.addProperty("legitEdition",1);return out;}
    public static Settings decode(JsonObject data){
        if(data.size()>64)throw new IllegalArgumentException("Too many cosmetic options");var s=Settings.detached();for(String root:List.of("roosterHat","chinaHat","cosmeticWings","cosmeticMantle","cosmeticHeadpiece"))s.set(root,0);
        for(var entry:data.entrySet()){
            if(entry.getKey().equals("legitEdition")){if(!entry.getValue().isJsonPrimitive()||!entry.getValue().getAsJsonPrimitive().isNumber()||entry.getValue().getAsDouble()!=1)throw new IllegalArgumentException("Invalid edition");s.legitBadge=true;continue;}
            if(!KEYS.contains(entry.getKey())||!entry.getValue().isJsonPrimitive()||!entry.getValue().getAsJsonPrimitive().isNumber())throw new IllegalArgumentException("Unknown cosmetic option");
            double value=entry.getValue().getAsDouble();if(!Double.isFinite(value))throw new IllegalArgumentException("Invalid cosmetic value");s.set(entry.getKey(),value);
        }
        s.set("customAccent",1);return s;
    }
    public static Map<UUID,Settings> decodePlayers(JsonObject json,UUID self,Set<UUID> requested){
        if(!json.has("schema")||json.get("schema").getAsDouble()!=1||!json.has("players")||!json.get("players").isJsonArray()||json.getAsJsonArray("players").size()>64)throw new IllegalArgumentException("Invalid registry response");
        Map<UUID,Settings> out=new HashMap<>();for(var item:json.getAsJsonArray("players"))try{var p=item.getAsJsonObject();UUID uuid=UUID.fromString(p.get("uuid").getAsString());if(!uuid.equals(self)&&requested.contains(uuid))out.put(uuid,decode(p.getAsJsonObject("cosmetics")));}catch(RuntimeException ignored){}return Map.copyOf(out);
    }
    private CosmeticProfile(){}
}
