package dev.freevisuals.client.config;
import com.google.gson.*;

/** A media file's own display settings. Placement is stored by its stable HUD slot. */
public record MediaSlot(String name,String file,int width,int opacity) {
 public MediaSlot {name=clean(name,70);file=clean(file,2048);width=Math.clamp(width,80,640);opacity=Math.clamp(opacity,10,100);}
 private static String clean(String s,int max){return s==null?"":s.codePoints().filter(c->!Character.isISOControl(c)).limit(max).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();}
 public MediaSlot file(String value){return new MediaSlot(name,value,width,opacity);}public MediaSlot size(int value){return new MediaSlot(name,file,value,opacity);}public MediaSlot opacity(int value){return new MediaSlot(name,file,width,value);}public MediaSlot name(String value){return new MediaSlot(value,file,width,opacity);}
 public JsonObject json(){var o=new JsonObject();o.addProperty("name",name);o.addProperty("file",file);o.addProperty("width",width);o.addProperty("opacity",opacity);return o;}
 public static MediaSlot parse(JsonObject o,String fallback){return new MediaSlot(o.get("name").getAsString(),o.has("file")?o.get("file").getAsString():fallback,o.get("width").getAsInt(),o.get("opacity").getAsInt());}
}
