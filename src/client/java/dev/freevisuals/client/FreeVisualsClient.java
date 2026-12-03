package dev.freevisuals.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.freevisuals.client.config.Settings;
import dev.freevisuals.client.render.GlassRenderer;
import dev.freevisuals.client.render.HudSystem;
import dev.freevisuals.client.media.MusicService;
import dev.freevisuals.client.render.ZoomAnimation;
import dev.freevisuals.client.ui.GlassScreen;
import dev.freevisuals.client.ui.HudEditorScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FreeVisualsClient implements ClientModInitializer {
    public static final Logger LOG=LoggerFactory.getLogger("FreeVisuals");
    public static Settings CONFIG;
    public static final GlassRenderer RENDERER=new GlassRenderer();
    public static KeyMapping MENU,ZOOM,WATERMARK,FREELOOK,ROOM_TALK,ROOM_MARK;
    public static dev.freevisuals.client.online.RoomService ROOMS;
    private static boolean markDown,talkDown,talkToggled;private static int talkMode;private static String talkRoom="";
    public static MusicService MUSIC;
    public static dev.freevisuals.client.online.OnlineService ONLINE;
    private static long onlineSampled;
    public static dev.freevisuals.client.presence.DiscordPresence PRESENCE;
    private static final ZoomAnimation ZOOM_ANIMATION=new ZoomAnimation();
    public static float zoomFactor(){return CONFIG==null?1:(float)ZOOM_ANIMATION.sample(zooming(),CONFIG.value("zoomFactor"),CONFIG.value("zoomDuration"),System.nanoTime());}
    private static boolean menuWasDown,watermarkWasDown,renderFailed,testOpened;
    private static boolean effectsFailed;
    public static void worldEffects(org.joml.Matrix4fc projection,org.joml.Matrix4fc view){if(effectsFailed)return;try{dev.freevisuals.client.effects.WorldEffects.render(projection,view);}catch(Throwable error){effectsFailed=true;LOG.error("World cosmetics disabled after a rendering error",error);}}
    private static Double previousDamageTilt;
    private static long sessionStarted=System.nanoTime();
    private static boolean wasInWorld;
    private static boolean zoomWasDown,zoomToggled;
    private static int previousZoomMode,previousZoomKey;
    public static long sessionSeconds(){return(System.nanoTime()-sessionStarted)/1_000_000_000L;}

    @Override public void onInitializeClient(){
        CONFIG=new Settings();var category=KeyMapping.Category.register(Identifier.fromNamespaceAndPath("freevisuals","main"));
        MENU=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.freevisuals.menu",InputConstants.Type.KEYSYM,CONFIG.menuKey,category));
        ZOOM=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.freevisuals.zoom",InputConstants.Type.KEYSYM,CONFIG.zoomKey,category));
        WATERMARK=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.freevisuals.watermark",InputConstants.Type.KEYSYM,CONFIG.watermarkKey,category));
        FREELOOK=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.freevisuals.freelook",InputConstants.Type.KEYSYM,CONFIG.freelookKey,category));
        ROOM_TALK=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.freevisuals.room_talk",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_B,category));
        ROOM_MARK=KeyBindingHelper.registerKeyBinding(new KeyMapping("key.freevisuals.room_mark",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_N,category));
        ClientTickEvents.END_CLIENT_TICK.register(FreeVisualsClient::tick);
        net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.server.packs.PackType.CLIENT_RESOURCES).registerReloadListener(new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener(){
            public Identifier getFabricId(){return Identifier.fromNamespaceAndPath("freevisuals","item_icons");}
            public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager manager){dev.freevisuals.client.render.ItemIcons.invalidate();}
        });
        ClientLifecycleEvents.CLIENT_STARTED.register(FreeVisualsClient::onClientStarted);
        ClientLifecycleEvents.CLIENT_STOPPING.register(c->{dev.freevisuals.client.input.CustomCursor.close();dev.freevisuals.client.cosmetic.Pets.close();Freecam.stop();dev.freevisuals.client.media.LocalMedia.close();Freelook.stop(c);if(MUSIC!=null)MUSIC.close();if(ONLINE!=null)ONLINE.close();if(ROOMS!=null)ROOMS.close();if(PRESENCE!=null)PRESENCE.close();if(previousDamageTilt!=null){c.options.damageTiltStrength().set(previousDamageTilt);previousDamageTilt=null;}safeSave();});
        AttackEntityCallback.EVENT.register((player,world,hand,entity,hit)->{
            if(world.isClientSide()&&player==Minecraft.getInstance().player)dev.freevisuals.client.effects.CombatEffects.attack(entity);
            return InteractionResult.PASS;
        });
        LOG.info("FreeVisuals initialized for Minecraft 1.21.11 / Fabric. Open with RIGHT SHIFT.");
    }
    private static void onClientStarted(Minecraft client){
        ROOMS=new dev.freevisuals.client.online.RoomService();ROOMS.markerFeedback(()->client.execute(dev.freevisuals.client.ui.UiSounds::marker));ROOMS.chatListener(message->client.execute(()->{if(dev.freevisuals.client.uno.UnoRoom.receive(message))return;client.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("[FV Комната] ").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE).append(net.minecraft.network.chat.Component.literal(message.name()+": ").withStyle(net.minecraft.ChatFormatting.WHITE)).append(net.minecraft.network.chat.Component.literal(message.text()).withStyle(net.minecraft.ChatFormatting.GRAY)));}));
        PRESENCE=new dev.freevisuals.client.presence.DiscordPresence();
        ONLINE=new dev.freevisuals.client.online.OnlineService(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("freevisuals"));
        MUSIC=new MusicService(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("freevisuals"));
        var window=client.getWindow();
        if(window!=null&&window.getWidth()>0&&window.getHeight()>0){CONFIG.migrateHud(window.getWidth(),window.getHeight());safeSave();}
    }
    public static void syncKeys(){MENU.setKey(InputConstants.Type.KEYSYM.getOrCreate(CONFIG.menuKey));ZOOM.setKey(InputConstants.Type.KEYSYM.getOrCreate(CONFIG.zoomKey));WATERMARK.setKey(InputConstants.Type.KEYSYM.getOrCreate(CONFIG.watermarkKey));if(FREELOOK!=null)FREELOOK.setKey(InputConstants.Type.KEYSYM.getOrCreate(CONFIG.freelookKey));KeyMapping.resetMapping();zoomToggled=false;}
    public static boolean down(int key){if(key<GLFW.GLFW_KEY_SPACE||key>GLFW.GLFW_KEY_LAST)return false;var c=Minecraft.getInstance();return GLFW.glfwGetKey(c.getWindow().handle(),key)==GLFW.GLFW_PRESS;}
    public static boolean zooming(){return CONFIG!=null&&CONFIG.enabled("zoom")&&Minecraft.getInstance().screen==null&&ZOOM!=null&&(CONFIG.integer("zoomMode")==0?ZOOM.isDown():zoomToggled);}
    public static boolean watermarkVisible(){return CONFIG!=null&&CONFIG.enabled("watermark")&&(CONFIG.integer("watermarkMode")==0||down(CONFIG.watermarkKey));}
    private static void tick(Minecraft c){
        dev.freevisuals.client.ui.VisualUiSmoke.tick(c);
        dev.freevisuals.client.notifications.Notifications.tick(c);
        dev.freevisuals.client.input.FeatureBindings.tick(c);
        dev.freevisuals.client.input.CustomCursor.tick(c);
        PerformanceSettings.tick(c);
        Freecam.tick(c);PearlBind.tick(c);AuctionWatch.tick(c);dev.freevisuals.client.uno.UnoRoom.tick(c);
        dev.freevisuals.client.media.LocalMedia.tick(c);
        FakePlayers.tick(c);
        dev.freevisuals.client.cosmetic.Rooster.tick(c);
        Freelook.update(c);
        if(ROOMS!=null){
            if(c.level==null||c.player==null){if(ROOMS.connected())ROOMS.leave();talkToggled=false;talkDown=false;}
            else {ROOMS.world(c.level.dimension().identifier().toString());ROOMS.arrive(c.level.dimension().identifier().toString(),c.player.getX(),c.player.getY(),c.player.getZ());if(!talkRoom.equals(ROOMS.code())||talkMode!=CONFIG.integer("roomTalkMode")||!ROOMS.connected()||!ROOMS.voice()||ROOMS.muted()||!c.isWindowActive()){talkToggled=false;talkDown=ROOM_TALK.isDown();talkMode=CONFIG.integer("roomTalkMode");talkRoom=ROOMS.code();}boolean talk=c.screen==null&&c.isWindowActive()&&ROOM_TALK.isDown();if(CONFIG.integer("roomTalkMode")==1){if(talk&&!talkDown)talkToggled=!talkToggled;ROOMS.talking(talkToggled&&c.isWindowActive()&&c.screen==null);}else{talkToggled=false;ROOMS.talking(talk);}talkDown=talk;boolean down=c.screen==null&&ROOM_MARK.isDown();if(down&&!markDown){var hit=c.hitResult;var pos=hit==null?c.player.position():hit.getLocation();ROOMS.mark(pos.x,pos.y,pos.z);}markDown=down;}
        }
        if(ONLINE!=null&&System.nanoTime()-onlineSampled>1_000_000_000L){
            onlineSampled=System.nanoTime();var ids=new java.util.LinkedHashSet<java.util.UUID>();
            if(c.level!=null&&c.player!=null)c.level.players().stream().filter(p->p!=c.player).sorted(java.util.Comparator.comparingDouble(p->p.distanceToSqr(c.player))).limit(64).forEach(p->ids.add(p.getUUID()));
            if(c.getConnection()!=null)for(var info:c.getConnection().getOnlinePlayers()){if(ids.size()>=64)break;ids.add(info.getProfile().id());}
            ONLINE.configure(CONFIG.enabled("online")&&c.player!=null,c.player==null?null:c.player.getUUID(),c.player==null?"":c.player.getGameProfile().name(),dev.freevisuals.client.online.CosmeticProfile.export(CONFIG),java.util.List.copyOf(ids));
        }
        ChatMacros.tick(c);
        dev.freevisuals.client.effects.WorldEffects.tick(c);
        if(PRESENCE!=null)PRESENCE.configure(CONFIG.enabled("discordPresence")&&!(StreamerMode.active()&&CONFIG.enabled("streamerDiscord")),CONFIG.discordApplicationId,CONFIG.discordAssetKey,c.level==null?dev.freevisuals.client.presence.DiscordPresence.Scene.MENU:c.hasSingleplayerServer()?dev.freevisuals.client.presence.DiscordPresence.Scene.SINGLEPLAYER:dev.freevisuals.client.presence.DiscordPresence.Scene.MULTIPLAYER);
        if(!Freecam.active()&&CONFIG.enabled("autoSprint") && c.player!=null && c.screen==null && c.options.keyUp.isDown() && !c.player.isCrouching() && !c.player.isUsingItem() && !c.player.horizontalCollision && c.player.getFoodData().getFoodLevel()>6) c.player.setSprinting(true);
        if(MUSIC!=null)MUSIC.configure(CONFIG.enabled("musicPlayer")||CONFIG.enabled("worldMusicText"),CONFIG.enabled("onlineLyrics"));
        int menuKey=KeyBindingHelper.getBoundKeyOf(MENU).getValue(),zoomKey=KeyBindingHelper.getBoundKeyOf(ZOOM).getValue(),watermarkKey=KeyBindingHelper.getBoundKeyOf(WATERMARK).getValue(),freelookKey=FREELOOK==null?CONFIG.freelookKey:KeyBindingHelper.getBoundKeyOf(FREELOOK).getValue();
        if(menuKey!=CONFIG.menuKey||zoomKey!=CONFIG.zoomKey||watermarkKey!=CONFIG.watermarkKey||freelookKey!=CONFIG.freelookKey){CONFIG.menuKey=menuKey;CONFIG.zoomKey=zoomKey;CONFIG.watermarkKey=watermarkKey;CONFIG.freelookKey=freelookKey;safeSave();}
        boolean menuDown=down(KeyBindingHelper.getBoundKeyOf(MENU).getValue());
        if(menuDown&&!menuWasDown&&(c.screen==null||c.screen instanceof TitleScreen||c.screen instanceof dev.freevisuals.client.ui.FreeTitleScreen))c.setScreen(new GlassScreen(c.screen));
        menuWasDown=menuDown;
        boolean wm=down(CONFIG.watermarkKey);if(wm&&!watermarkWasDown&&c.screen==null&&CONFIG.integer("watermarkMode")==0){CONFIG.toggle("watermark");safeSave();}watermarkWasDown=wm;
        if(previousZoomMode!=CONFIG.integer("zoomMode")||previousZoomKey!=CONFIG.zoomKey){zoomToggled=false;previousZoomMode=CONFIG.integer("zoomMode");previousZoomKey=CONFIG.zoomKey;}
        boolean zoom=down(CONFIG.zoomKey);if(zoom&&!zoomWasDown&&c.screen==null&&CONFIG.integer("zoomMode")==1)zoomToggled=!zoomToggled;zoomWasDown=zoom;
        if(c.level!=null&&!wasInWorld)sessionStarted=System.nanoTime();if(c.level==null){ZOOM_ANIMATION.reset();zoomToggled=false;}wasInWorld=c.level!=null;
        if(CONFIG.enabled("noHurtCam")){if(previousDamageTilt==null)previousDamageTilt=c.options.damageTiltStrength().get();if(c.options.damageTiltStrength().get()!=0)c.options.damageTiltStrength().set(0.0);}else if(previousDamageTilt!=null){c.options.damageTiltStrength().set(previousDamageTilt);previousDamageTilt=null;}
        if(Boolean.getBoolean("freevisuals.test.open")&&!testOpened&&(c.screen instanceof TitleScreen||c.screen instanceof dev.freevisuals.client.ui.FreeTitleScreen)){testOpened=true;c.setScreen(new GlassScreen(c.screen));}
    }
    public static boolean safeSave(){try{CONFIG.save();return true;}catch(RuntimeException e){LOG.error("FreeVisuals could not save",e);dev.freevisuals.client.notifications.Notifications.post(dev.freevisuals.client.notifications.NotificationFeed.Type.ERROR,dev.freevisuals.client.notifications.NotificationFeed.Channel.SYSTEM,"Не удалось сохранить настройки","Подробности находятся в latest.log");return false;}}
    public static boolean dialogHidesHud(){var screen=Minecraft.getInstance().screen;return screen instanceof dev.freevisuals.client.ui.VisualScreen||screen instanceof dev.freevisuals.client.ui.RoomsScreen||screen instanceof dev.freevisuals.client.ui.OnlineSettingsScreen||screen instanceof dev.freevisuals.client.ui.AudioSettingsScreen||screen instanceof dev.freevisuals.client.ui.MemberAudioScreen||screen instanceof dev.freevisuals.client.ui.WaypointsScreen||screen instanceof net.minecraft.client.gui.screens.DeathScreen;}
    public static void render(){
        if(CONFIG==null||renderFailed)return;var c=Minecraft.getInstance();if(c.getWindow().getWidth()<1||c.getWindow().getHeight()<1)return;
        dev.freevisuals.client.render.GlassShards.prune();
        boolean menu=c.screen instanceof GlassScreen||c.screen instanceof HudEditorScreen||c.screen instanceof dev.freevisuals.client.ui.VisualScreen;
        if(!menu&&(c.player==null||(c.options.hideGui||dialogHidesHud()||dev.freevisuals.client.ui.MenuSkin.applies(c.screen))&&!dev.freevisuals.client.render.HudTransitions.hasGl())){drawNotifications();dev.freevisuals.client.ui.ClosingWindows.finish(c);return;}
        try(var saved=new GlassRenderer.State()){
            if(c.screen instanceof GlassScreen screen){HudSystem.hide(RENDERER);screen.drawNative(RENDERER);}
            else if(c.screen instanceof HudEditorScreen editor)editor.drawNative(RENDERER);
            else if(c.screen instanceof dev.freevisuals.client.ui.VisualScreen screen){HudSystem.hide(RENDERER);screen.drawNative(RENDERER);}
            else{RENDERER.begin(1);RENDERER.capture((float)CONFIG.value("glassBlur"));if(c.options.hideGui||dialogHidesHud()||dev.freevisuals.client.ui.MenuSkin.applies(c.screen))HudSystem.hide(RENDERER);else {HudSystem.draw(RENDERER);dev.freevisuals.client.effects.KillOverlay.draw(RENDERER);}}
        }catch(Throwable error){renderFailed=true;LOG.error("FreeVisuals renderer disabled after an error; Minecraft rendering remains available",error);if(Boolean.getBoolean("freevisuals.test.stop"))c.stop();}
        drawNotifications();
        dev.freevisuals.client.ui.ClosingWindows.finish(c);
        dev.freevisuals.client.ui.VisualUiSmoke.afterDraw(c);
    }
    private static void drawNotifications(){try(var state=new GlassRenderer.State()){dev.freevisuals.client.notifications.Notifications.draw(RENDERER);}catch(Throwable error){LOG.warn("Notification drawing skipped",error);}}
    public static void postWorld(){
        if(CONFIG==null||renderFailed||Minecraft.getInstance().level==null)return;
        if(!dev.freevisuals.client.effects.KillOverlay.active()&&(!CONFIG.enabled("motionBlurEnabled")||CONFIG.value("motionBlur")==0)&&(!CONFIG.enabled("colorCorrection")||CONFIG.value("saturation")==100))return;
        try(var saved=new GlassRenderer.State()){RENDERER.begin(1);RENDERER.postProcess();}catch(Throwable error){renderFailed=true;LOG.error("FreeVisuals post-process failed",error);}
    }
}
