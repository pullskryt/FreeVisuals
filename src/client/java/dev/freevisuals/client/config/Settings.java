package dev.freevisuals.client.config;

import com.google.gson.*;
import dev.freevisuals.client.FreeVisualsClient;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public final class Settings {
    /** Ephemeral registry metadata; excluded from presets and local settings. */
    public boolean legitBadge;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path directory;
    public final EnumMap<HudElement,MediaSlot> mediaSlots=new EnumMap<>(HudElement.class);
    public boolean mediaPrimaryEnabled=true;public String mediaPrimaryName="Фото / видео 1";
    public final Map<String,Integer> featureBinds=new LinkedHashMap<>();
    public final Set<String> disabledFeatures=new HashSet<>();
    private final Map<String, Double> values = new LinkedHashMap<>();
    public final List<dev.freevisuals.client.notifications.AlertRule> alertRules=new ArrayList<>();
    public final Map<String,String> notificationFiles=new HashMap<>(),notificationNames=new HashMap<>();
    public final List<ChatBind> chatBinds=new ArrayList<>();
    public String discordApplicationId="",discordAssetKey="freevisuals";
    public String streamerNick="";
    // Machine-local paths are intentionally excluded from shared FV1 keys.
    public String cursorFile="",cursorName="";
    public String mediaFile="",skullFolder="",auctionQuery="",auctionTitle="Аукцион";
    public int freecamKey=GLFW.GLFW_KEY_G,pearlKey=-102;
    public String fakeName="FreeVisuals",customTotemSound="",customTotemName="";
    public String[] fakeGear={"minecraft:netherite_helmet","minecraft:netherite_chestplate","minecraft:netherite_leggings","minecraft:netherite_boots","minecraft:netherite_sword","minecraft:shield"};
    public String customHitSound="",customKillSound="",customHitName="",customKillName="";
    public int menuKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
    public int freelookKey = GLFW.GLFW_KEY_LEFT_ALT;
    public int zoomKey = GLFW.GLFW_KEY_C;
    public int watermarkKey = GLFW.GLFW_KEY_V;
    public String profile = "FreeVisuals";
    public double hudX = 24, hudY = 24;
    private final EnumMap<HudElement,HudPlacement> hud=new EnumMap<>(HudElement.class);
    private boolean migrateLegacyHud;
    private List<Preset> presetCache;
    public record Preset(String name, Path path, JsonObject data) {}
    public Settings() { this(FabricLoader.getInstance().getConfigDir().resolve(dev.freevisuals.client.Edition.LEGIT?"freevisuals-legit":"freevisuals")); }
    public Settings(Path directory) { this(directory,true); }
    private Settings(Path directory,boolean read){this.directory=directory;resetAll();if(read)load();}
    public static Settings detached(){return new Settings(Path.of("."),false);}
    public HudPlacement placement(HudElement element){return hud.getOrDefault(element,element.defaults());}
    public void place(HudElement element,HudPlacement placement){hud.put(element,placement);}
    public void resetHud(){for(var element:HudElement.values())hud.put(element,element.defaults());}
    public void migrateHud(float width,float height){if(migrateLegacyHud&&width>0&&height>0){place(HudElement.WATERMARK,new HudPlacement(hudX/width,hudY/height,1,0,0));migrateLegacyHud=false;}}
    public MediaSlot media(HudElement slot){if(slot==HudElement.MEDIA)return new MediaSlot(mediaPrimaryName,mediaFile,integer("mediaWidth"),integer("mediaOpacity"));return mediaSlots.getOrDefault(slot,new MediaSlot(slot.title,"",240,100));}
    public void media(HudElement slot,MediaSlot value){if(!slot.media())throw new IllegalArgumentException("Not media");if(slot==HudElement.MEDIA){mediaPrimaryName=value.name();mediaFile=value.file();set("mediaWidth",value.width());set("mediaOpacity",value.opacity());}else mediaSlots.put(slot,value);}
    public boolean hasMedia(HudElement slot){return slot==HudElement.MEDIA||mediaSlots.containsKey(slot);}
    public boolean mediaEnabled(HudElement slot){return enabled("mediaHud")&&(slot==HudElement.MEDIA?mediaPrimaryEnabled:enabled(slot.option));}
    public HudElement addMedia(){for(int i=2;i<=8;i++){var slot=HudElement.media(i);if(!mediaSlots.containsKey(slot)){mediaSlots.put(slot,new MediaSlot(slot.title,"",240,100));set(slot.option,1);set("mediaHud",1);place(slot,slot.defaults());return slot;}}return null;}
    public void removeMedia(HudElement slot){if(slot==HudElement.MEDIA){mediaFile="";mediaPrimaryEnabled=false;set("mediaPrimaryHud",0);}else{mediaSlots.remove(slot);set(slot.option,0);featureBinds.remove(slot.option);}place(slot,slot.defaults());}
    public boolean enabled(String key) { return value(key) > .5; }
    public double configuredValue(String key){return dev.freevisuals.client.Edition.allowed(key)?values.getOrDefault(key,0d):0;}
    public double value(String key) { if(!dev.freevisuals.client.Edition.allowed(key))return 0;return disabledFeatures.contains(key)?dev.freevisuals.client.input.FeatureBindings.NEUTRAL.getOrDefault(key,values.getOrDefault(key,0d)):values.getOrDefault(key,0d); }
    public int integer(String key) { return (int)Math.round(value(key)); }
    public void set(String key, double value) { if(!dev.freevisuals.client.Edition.allowed(key))value=0;disabledFeatures.remove(key);values.put(key, Catalog.find(key).validate(value));if(key.equals("mediaPrimaryHud"))mediaPrimaryEnabled=values.get(key)>.5; }
    public void toggle(String key) { set(key, enabled(key) ? 0 : 1); }
    public int accent() { return enabled("customAccent")?integer("accentColor"):new int[]{0xBD86FF, 0xA69AFF, 0xDF9CFF}[Math.max(0,Math.min(2,integer("accent")))]; }
    public void resetAll() { featureBinds.clear();disabledFeatures.clear();mediaSlots.clear();mediaPrimaryEnabled=true;mediaPrimaryName="Фото / видео 1";alertRules.clear();alertRules.addAll(dev.freevisuals.client.notifications.AlertRule.defaults());Catalog.options().forEach(o -> values.put(o.key(), dev.freevisuals.client.Edition.allowed(o.key())?o.initial():0d));resetHud(); }
    public void resetPage(Catalog.Page page) { page.groups().forEach(g -> g.options().forEach(o -> set(o.key(), o.initial()))); }
    public JsonObject snapshot() {
        JsonObject root = new JsonObject(), settings = new JsonObject();
        values.forEach(settings::addProperty); root.add("settings", settings);
        var media=new JsonObject();mediaSlots.forEach((slot,value)->media.add(slot.name(),value.json()));root.add("mediaSlots",media);root.addProperty("mediaPrimaryEnabled",mediaPrimaryEnabled);root.addProperty("mediaPrimaryName",mediaPrimaryName);
        root.add("featureBinds",GSON.toJsonTree(featureBinds));root.add("disabledFeatures",GSON.toJsonTree(disabledFeatures));
        JsonArray alerts=new JsonArray();for(var rule:alertRules)alerts.add(rule.json());root.add("alertRules",alerts);JsonObject audio=new JsonObject();notificationFiles.forEach((type,file)->{var v=new JsonObject();v.addProperty("file",file);v.addProperty("name",notificationNames.getOrDefault(type,"Свой звук"));audio.add(type,v);});root.add("notificationAudio",audio);
        root.addProperty("profile", profile); root.addProperty("menuKey", menuKey);
        root.addProperty("freelookKey",freelookKey); root.addProperty("zoomKey", zoomKey); root.addProperty("watermarkKey", watermarkKey);
        root.addProperty("discordApplicationId",discordApplicationId);root.addProperty("discordAssetKey",discordAssetKey);
        root.addProperty("cursorFile",cursorFile);root.addProperty("cursorName",cursorName);root.addProperty("mediaFile",mediaFile);root.addProperty("skullFolder",skullFolder);root.addProperty("auctionQuery",auctionQuery);root.addProperty("auctionTitle",auctionTitle);root.addProperty("freecamKey",freecamKey);root.addProperty("pearlKey",pearlKey);
        root.addProperty("streamerNick",streamerNick);root.addProperty("fakeName",fakeName);root.add("fakeGear",GSON.toJsonTree(fakeGear));root.addProperty("customTotemSound",customTotemSound);root.addProperty("customTotemName",customTotemName);
        root.addProperty("customHitSound",customHitSound);root.addProperty("customKillSound",customKillSound);root.addProperty("customHitName",customHitName);root.addProperty("customKillName",customKillName);
        JsonArray macros=new JsonArray();for(var bind:chatBinds){JsonObject b=new JsonObject();b.addProperty("id",bind.id());b.addProperty("key",bind.key());b.addProperty("message",bind.message());macros.add(b);}root.add("chatBinds",macros);
        JsonObject layout=new JsonObject();for(var element:HudElement.values()){HudPlacement p=placement(element);JsonObject v=new JsonObject();v.addProperty("x",p.x());v.addProperty("y",p.y());v.addProperty("scale",p.scale());v.addProperty("anchorX",p.anchorX());v.addProperty("anchorY",p.anchorY());layout.add(element.name(),v);}root.add("hud",layout);root.addProperty("format",2);
        return root;
    }
    public void apply(JsonObject root) {
        if(!root.has("settings")||!root.get("settings").isJsonObject())throw new IllegalArgumentException("Missing settings object");
        var previousMedia=new EnumMap<HudElement,MediaSlot>(mediaSlots);
        migrateLegacyHud=false;
        resetAll();
        if(root.has("alertRules")&&root.get("alertRules").isJsonArray()){alertRules.clear();var ids=new HashSet<String>();for(var v:root.getAsJsonArray("alertRules")){if(alertRules.size()>=32)break;try{var rule=dev.freevisuals.client.notifications.AlertRule.parse(v.getAsJsonObject());if(ids.add(rule.id()))alertRules.add(rule);}catch(RuntimeException ignored){}}}
        if(root.has("notificationAudio")&&root.get("notificationAudio").isJsonObject()){notificationFiles.clear();notificationNames.clear();var audio=root.getAsJsonObject("notificationAudio");for(var type:dev.freevisuals.client.notifications.NotificationFeed.Type.values())try{var v=audio.getAsJsonObject(type.name());String file=soundFile(v,"file");if(!file.isEmpty()){notificationFiles.put(type.name(),file);notificationNames.put(type.name(),soundName(v,"name"));}}catch(RuntimeException ignored){}}
        customHitSound=soundFile(root,"customHitSound");customKillSound=soundFile(root,"customKillSound");customHitName=soundName(root,"customHitName");customKillName=soundName(root,"customKillName");
        chatBinds.clear();if(!dev.freevisuals.client.Edition.LEGIT&&root.has("chatBinds")&&root.get("chatBinds").isJsonArray())for(var item:root.getAsJsonArray("chatBinds")){if(chatBinds.size()>=32)break;try{var b=item.getAsJsonObject();var bind=new ChatBind(b.get("id").getAsString(),key(b,"key",-1),b.get("message").getAsString());if(!bind.message().isBlank()&&!bind.message().equals("/"))chatBinds.add(bind);}catch(RuntimeException ignored){}}
        if (root.has("settings") && root.get("settings").isJsonObject()) {
            JsonObject settings = root.getAsJsonObject("settings");
            Catalog.options().forEach(o -> { try { if (settings.has(o.key())) set(o.key(),settings.get(o.key()).getAsDouble()); } catch (RuntimeException ignored) {} });
            if(!settings.has("motionBlurEnabled")&&settings.has("motionBlur"))set("motionBlurEnabled",value("motionBlur")>0?1:0);
        }
        discordApplicationId=presenceString(root,"discordApplicationId","");discordAssetKey=presenceString(root,"discordAssetKey","freevisuals");
        fakeName=string(root,"fakeName","FreeVisuals");customTotemSound=soundFile(root,"customTotemSound");customTotemName=soundName(root,"customTotemName");if(root.has("fakeGear")&&root.get("fakeGear").isJsonArray()){var a=root.getAsJsonArray("fakeGear");for(int i=0;i<Math.min(6,a.size());i++)try{String v=a.get(i).getAsString();if(v.length()<=4096)fakeGear[i]=v;}catch(RuntimeException ignored){}}
        String nick=presenceString(root,"streamerNick","");streamerNick=nick.length()<=28?nick:streamerNick;
        if(!dev.freevisuals.client.presence.DiscordPresence.validApplicationId(discordApplicationId)){discordApplicationId="";set("discordPresence",0);}
        if(!dev.freevisuals.client.presence.DiscordPresence.validAsset(discordAssetKey))discordAssetKey="freevisuals";
        profile = string(root, "profile", profile);
        menuKey = key(root,"menuKey",menuKey); zoomKey = key(root,"zoomKey",zoomKey); watermarkKey = key(root,"watermarkKey",watermarkKey);
        freelookKey = key(root,"freelookKey",GLFW.GLFW_KEY_LEFT_ALT);
        if(!root.has("freelookKey")&&chatBinds.stream().anyMatch(b->b.key()==freelookKey))freelookKey=GLFW.GLFW_KEY_UNKNOWN;
        hudX = number(root,"hudX",hudX,0,10000); hudY = number(root,"hudY",hudY,0,10000);
        if(root.has("hud")&&root.get("hud").isJsonObject()){
            JsonObject layout=root.getAsJsonObject("hud");for(var element:HudElement.values())if(layout.has(element.name())&&layout.get(element.name()).isJsonObject()){var v=layout.getAsJsonObject(element.name());HudPlacement previous=placement(element);place(element,new HudPlacement(number(v,"x",previous.x(),0,1),number(v,"y",previous.y(),0,1),number(v,"scale",previous.scale(),.4,2.5),number(v,"anchorX",previous.anchorX(),0,1),number(v,"anchorY",previous.anchorY(),0,1)));}
        }else if(root.has("hudX")||root.has("hudY"))migrateLegacyHud=true;
        mediaPrimaryEnabled=!root.has("mediaPrimaryEnabled")||root.get("mediaPrimaryEnabled").getAsBoolean();if(root.getAsJsonObject("settings").has("mediaPrimaryHud"))mediaPrimaryEnabled=enabled("mediaPrimaryHud");else set("mediaPrimaryHud",mediaPrimaryEnabled?1:0);mediaPrimaryName=localText(root,"mediaPrimaryName","Фото / видео 1",70);
        if(root.has("mediaSlots")&&root.get("mediaSlots").isJsonObject())for(var entry:root.getAsJsonObject("mediaSlots").entrySet())try{var slot=HudElement.valueOf(entry.getKey());if(slot.media()&&slot!=HudElement.MEDIA)mediaSlots.put(slot,MediaSlot.parse(entry.getValue().getAsJsonObject(),previousMedia.containsKey(slot)?previousMedia.get(slot).file():""));}catch(RuntimeException ignored){}
        cursorFile=localText(root,"cursorFile",cursorFile,80);if(!cursorFile.isBlank()&&!cursorFile.matches("[a-f0-9-]{36}\\.png"))cursorFile="";cursorName=localText(root,"cursorName",cursorName,160);
        mediaFile=localText(root,"mediaFile",mediaFile,2048);skullFolder=localText(root,"skullFolder",skullFolder,2048);auctionQuery=localText(root,"auctionQuery","",128);auctionTitle=localText(root,"auctionTitle","Аукцион",128);
        freecamKey=key(root,"freecamKey",GLFW.GLFW_KEY_G);pearlKey=(int)number(root,"pearlKey",-102,-111,GLFW.GLFW_KEY_LAST);if(!validPearlKey(pearlKey))pearlKey=-102;
        if(root.has("featureBinds")&&root.get("featureBinds").isJsonObject()){var definitions=dev.freevisuals.client.input.FeatureBindings.definitions();for(var entry:root.getAsJsonObject("featureBinds").entrySet())try{int key=entry.getValue().getAsInt();if(definitions.containsKey(entry.getKey())&&key!=-1&&dev.freevisuals.client.input.FeatureBindings.valid(key))featureBinds.put(entry.getKey(),key);}catch(RuntimeException ignored){}}
        if(root.has("disabledFeatures")&&root.get("disabledFeatures").isJsonArray())for(var item:root.getAsJsonArray("disabledFeatures"))try{String key=item.getAsString();if(dev.freevisuals.client.input.FeatureBindings.NEUTRAL.containsKey(key))disabledFeatures.add(key);}catch(RuntimeException ignored){}
        repairKeyConflicts();
        var requestedBinds=new LinkedHashMap<>(featureBinds);featureBinds.clear();for(var entry:requestedBinds.entrySet())if(!conflicts("feature:"+entry.getKey(),entry.getValue()))featureBinds.put(entry.getKey(),entry.getValue());
    }
    public static boolean validPearlKey(int key){return key==-1||key>=32&&key<=GLFW.GLFW_KEY_LAST||key<=-100&&key>=-107||key==-110||key==-111;}
    private static String localText(JsonObject o,String key,String fallback,int max){try{String v=o.get(key).getAsString().replaceAll("[\\p{Cntrl}]","");return v.substring(0,Math.min(max,v.length()));}catch(Exception e){return fallback;}}
    private void repairKeyConflicts(){if(menuKey<GLFW.GLFW_KEY_SPACE)menuKey=GLFW.GLFW_KEY_RIGHT_SHIFT;if(zoomKey==menuKey)zoomKey=GLFW.GLFW_KEY_UNKNOWN;if(watermarkKey==menuKey||watermarkKey>=0&&watermarkKey==zoomKey)watermarkKey=GLFW.GLFW_KEY_UNKNOWN;if(freelookKey==menuKey||freelookKey>=0&&(freelookKey==zoomKey||freelookKey==watermarkKey))freelookKey=GLFW.GLFW_KEY_UNKNOWN;if(freecamKey>=0&&(List.of(menuKey,zoomKey,watermarkKey,freelookKey).contains(freecamKey)||chatBinds.stream().anyMatch(b->b.key()==freecamKey)))freecamKey=-1;if(pearlKey>=0&&(pearlKey==freecamKey||List.of(menuKey,zoomKey,watermarkKey,freelookKey).contains(pearlKey)))pearlKey=-1;Set<Integer> keys=new HashSet<>(List.of(menuKey,zoomKey,watermarkKey,freelookKey,freecamKey,pearlKey));Set<String> ids=new HashSet<>();for(int i=0;i<chatBinds.size();i++){var b=chatBinds.get(i);if(!ids.add(b.id())){chatBinds.remove(i--);continue;}if(b.key()>=0&&!keys.add(b.key()))chatBinds.set(i,new ChatBind(b.id(),-1,b.message()));}}
    public boolean conflicts(String binding,int key){return (key>=0||key<=-100)&&(!binding.equals("freecam")&&freecamKey==key||!binding.equals("pearl")&&pearlKey==key||!binding.equals("menu")&&menuKey==key||!binding.equals("zoom")&&zoomKey==key||!binding.equals("watermark")&&watermarkKey==key||!binding.equals("freelook")&&freelookKey==key||chatBinds.stream().anyMatch(b->!("macro:"+b.id()).equals(binding)&&b.key()==key)||featureBinds.entrySet().stream().anyMatch(e->!("feature:"+e.getKey()).equals(binding)&&e.getValue()==key));}
    private static int key(JsonObject o,String name,int fallback) { int key=(int)number(o,name,fallback,GLFW.GLFW_KEY_UNKNOWN,GLFW.GLFW_KEY_LAST);return key==GLFW.GLFW_KEY_UNKNOWN||key>=GLFW.GLFW_KEY_SPACE?key:fallback; }
    private static String presenceString(JsonObject o,String key,String fallback){try{String s=o.get(key).getAsString().strip();return s.length()<=128?s:fallback;}catch(RuntimeException e){return fallback;}}
    private static String soundFile(JsonObject o,String key){try{String s=o.get(key).getAsString();return s.matches("[a-f0-9-]{36}\\.(ogg|wav)")?s:"";}catch(Exception e){return "";}}
    private static String soundName(JsonObject o,String key){try{String s=o.get(key).getAsString().replaceAll("[\\p{Cntrl}]","");return s.substring(0,Math.min(160,s.length()));}catch(Exception e){return "";}}
    private static String string(JsonObject o,String key,String fallback) { try { return o.has(key)?o.get(key).getAsString().substring(0,Math.min(28,o.get(key).getAsString().length())):fallback; } catch(RuntimeException e){return fallback;} }
    private static double number(JsonObject o,String key,double fallback,double min,double max) { try { double v=o.get(key).getAsDouble();return Double.isFinite(v)?Math.max(min,Math.min(max,v)):fallback; } catch(RuntimeException e){return fallback;} }
    private void load() { Path file=directory.resolve("config.json");if(Files.exists(file))try { apply(JsonParser.parseString(Files.readString(file)).getAsJsonObject()); }catch(Exception e){FreeVisualsClient.LOG.warn("FreeVisuals config could not be read; defaults retained",e);} }
    public void save() { try { write(directory.resolve("config.json"),snapshot()); }catch(IOException e){FreeVisualsClient.LOG.error("Unable to save FreeVisuals config",e);throw new IllegalStateException("Не удалось сохранить конфиг",e);} }
    private static void write(Path file,JsonObject object)throws IOException {
        Files.createDirectories(file.getParent());Path temp=Files.createTempFile(file.getParent(),"freevisuals-",".tmp");
        try { Files.writeString(temp,GSON.toJson(object));try {Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);} }finally{Files.deleteIfExists(temp);}
    }
    public List<Preset> presets() {
        if(presetCache!=null)return presetCache;
        List<Preset> result=new ArrayList<>();Path folder=directory.resolve("presets");if(!Files.isDirectory(folder))return presetCache=List.of();
        try(var files=Files.list(folder)){files.filter(p->p.getFileName().toString().endsWith(".json")).limit(20).forEach(p->{try{JsonObject data=JsonParser.parseString(Files.readString(p)).getAsJsonObject();if(!data.has("settings")||!data.get("settings").isJsonObject())return;result.add(new Preset(string(data,"profile","Без названия"),p,data));}catch(Exception e){FreeVisualsClient.LOG.warn("Skipping invalid preset {}",p);}});}catch(IOException e){FreeVisualsClient.LOG.warn("Cannot list presets",e);}result.sort(Comparator.comparing(Preset::name,String.CASE_INSENSITIVE_ORDER));presetCache=List.copyOf(result);return presetCache;
    }
    public void invalidatePresets(){presetCache=null;}
    public void savePreset(String name)throws IOException {
        name=name.strip();if(name.isEmpty())throw new IOException("Нужно название пресета");if(name.length()>28)name=name.substring(0,28);
        final String normalizedName=name;
        var previous=presets().stream().filter(p->p.name().equals(normalizedName)).findFirst();
        String oldProfile=profile;profile=name;try{write(previous.map(Preset::path).orElseGet(()->directory.resolve("presets").resolve(UUID.randomUUID()+".json")),snapshot());invalidatePresets();save();}catch(IOException|RuntimeException e){profile=oldProfile;throw e;}
    }
    public void deletePreset(Preset preset)throws IOException { if(preset.path().normalize().getParent().equals(directory.resolve("presets").normalize())){Files.deleteIfExists(preset.path());invalidatePresets();} }
    public void renamePreset(Preset preset,String name)throws IOException {
        name=name.strip();if(name.isEmpty())throw new IOException("Нужно название");name=name.substring(0,Math.min(28,name.length()));
        for(var other:presets())if(!other.path().equals(preset.path())&&other.name().equals(name))throw new IOException("Пресет с таким именем уже есть");
        if(!preset.path().normalize().getParent().equals(directory.resolve("presets").normalize()))throw new IOException("Invalid preset path");
        JsonObject data=preset.data().deepCopy();data.addProperty("profile",name);write(preset.path(),data);invalidatePresets();if(profile.equals(preset.name())){profile=name;save();}
    }
}
