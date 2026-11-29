package dev.freevisuals.client.config;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Offline, versioned share key. Feature letters and option order are frozen in KeySchemaV1. */
public final class ConfigKey {
    public static final int MAX_LENGTH=65_536;
    private static final int MAX_METADATA=131_072;
    private static final Gson JSON=new Gson();
    public record Feature(String letter,List<String> options){}
    public static List<Feature> schema(){return KeySchemaV1.FEATURES;}
    private static String checksum(String value){CRC32 crc=new CRC32();crc.update(value.getBytes(StandardCharsets.UTF_8));return String.format(Locale.ROOT,"%08x",crc.getValue());}
    public static String encode(Settings settings){
        StringBuilder result=new StringBuilder("FV1");
        for(Feature feature:schema()){
            result.append('|').append(feature.letter).append('=');boolean first=true;
            for(String key:feature.options){if(!first)result.append(',');first=false;Option option=Catalog.find(key);result.append(Long.toString(Math.round(settings.configuredValue(key)/option.step()),36));}
        }
        JsonObject metadata=settings.snapshot();metadata.remove("settings");if(metadata.has("mediaSlots"))for(var entry:metadata.getAsJsonObject("mediaSlots").entrySet())entry.getValue().getAsJsonObject().remove("file");for(String local:List.of("mediaFile","skullFolder","notificationAudio","cursorFile","cursorName"))metadata.remove(local);
        try{
            ByteArrayOutputStream packed=new ByteArrayOutputStream();try(var stream=new DeflaterOutputStream(packed)){stream.write(JSON.toJson(metadata).getBytes(StandardCharsets.UTF_8));}
            result.append("|~=").append(Base64.getUrlEncoder().withoutPadding().encodeToString(packed.toByteArray()));
        }catch(IOException e){throw new IllegalStateException("Не удалось создать ключ",e);}
        String body=result.toString(),key=body+"|#="+checksum(body);
        if(key.length()>MAX_LENGTH)throw new IllegalArgumentException("Конфиг слишком большой");return key;
    }
    public static JsonObject decode(String input){
        if(input==null||input.length()>MAX_LENGTH)throw new IllegalArgumentException("Ключ слишком длинный");
        String value=input.replaceAll("[ \\t\\r\\n]","");if(!value.startsWith("FV1|"))throw new IllegalArgumentException("Нужен ключ FreeVisuals FV1");
        int tail=value.lastIndexOf("|#=");if(tail<4||value.length()-tail!=11)throw new IllegalArgumentException("Ключ обрезан или повреждён");
        String body=value.substring(0,tail);if(!checksum(body).equalsIgnoreCase(value.substring(tail+3)))throw new IllegalArgumentException("Ключ повреждён: не совпадает контрольная сумма");
        Map<String,Feature> features=new LinkedHashMap<>();for(var feature:schema())features.put(feature.letter,feature);
        Set<String> seen=new HashSet<>();JsonObject settings=new JsonObject(),metadata=null;
        for(String section:body.substring(4).split("\\|",-1)){
            int equals=section.indexOf('=');if(equals!=1)throw new IllegalArgumentException("Некорректный блок ключа");
            String letter=section.substring(0,1),data=section.substring(2);if(!seen.add(letter))throw new IllegalArgumentException("Функция в ключе повторяется");
            if(letter.equals("~")){metadata=metadata(data);continue;}
            Feature feature=features.get(letter);if(feature==null)throw new IllegalArgumentException("Неизвестная функция: "+letter);
            String[] numbers=data.split(",",-1);if(numbers.length!=feature.options.size())throw new IllegalArgumentException("Неполные настройки функции "+letter);
            for(int i=0;i<numbers.length;i++){
                Option option=Catalog.find(feature.options.get(i));double number;
                try{number=Long.parseLong(numbers[i],36)*option.step();}catch(NumberFormatException e){throw new IllegalArgumentException("Неверное значение функции "+letter);}
                if(!Double.isFinite(number)||number<option.min()-.000001||number>option.max()+.000001)throw new IllegalArgumentException("Значение вне диапазона: "+option.title());
                settings.addProperty(option.key(),option.validate(number));
            }
        }
        if(metadata==null||schema().subList(0,54).stream().anyMatch(f->!seen.contains(f.letter())))throw new IllegalArgumentException("В ключе не хватает параметров");
        metadata.add("settings",settings);return metadata;
    }
    private static JsonObject metadata(String data){
        try{
            byte[] compressed=Base64.getUrlDecoder().decode(data);ByteArrayOutputStream unpacked=new ByteArrayOutputStream();
            try(var stream=new InflaterInputStream(new ByteArrayInputStream(compressed))){byte[] block=new byte[2048];int count;while((count=stream.read(block))!=-1){if(unpacked.size()+count>MAX_METADATA)throw new IllegalArgumentException("Слишком много данных в ключе");unpacked.write(block,0,count);}}
            String json=unpacked.toString(StandardCharsets.UTF_8);int depth=0;boolean quoted=false,escaped=false;
            for(char c:json.toCharArray()){if(quoted){if(escaped)escaped=false;else if(c=='\\')escaped=true;else if(c=='"')quoted=false;}else if(c=='"')quoted=true;else if(c=='{'||c=='['){if(++depth>16)throw new IllegalArgumentException("Некорректная структура ключа");}else if(c=='}'||c==']')depth--;}
            JsonObject root=JsonParser.parseString(json).getAsJsonObject();if(root.has("settings"))throw new IllegalArgumentException("Дублирующиеся параметры");return root;
        }catch(IOException|JsonParseException|IllegalStateException e){throw new IllegalArgumentException("Не удалось прочитать данные ключа",e);}
    }
    private ConfigKey(){}
}
