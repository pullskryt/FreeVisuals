package dev.freevisuals.client.notifications;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import dev.freevisuals.client.config.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import static dev.freevisuals.client.notifications.NotificationFeed.*;

/** One UI event path. Worker threads enqueue data; only the client thread touches sound/GL. */
public final class Notifications {
    public static final NotificationFeed FEED=new NotificationFeed();
    private record Pending(Type type,Channel channel,String title,String body,Action action,int sound){}
    private record Bounds(long id,float x,float y,float w,float h,Action action){}
    private static final ConcurrentLinkedQueue<Pending> pending=new ConcurrentLinkedQueue<>();
    private static final List<Bounds> bounds=new ArrayList<>();private static long lastSound;
    private static boolean roomConnected;private static String previousRoomStatus="",previousRoom="";
    public static void post(Type type,Channel channel,String title,String body){post(type,channel,title,body,Action.NONE);}
    public static void post(Type type,Channel channel,String title,String body,Action action){post(type,channel,title,body,action,-1);}
    public static void post(Type type,Channel channel,String title,String body,Action action,int sound){if(pending.size()<64)pending.offer(new Pending(type,channel,title,body,action,sound));}
    public static void module(String title,boolean enabled){post(Type.INFO,Channel.MODULE,title,enabled?"Модуль включён":"Модуль выключен");}
    private static boolean allowed(Channel channel){var s=FreeVisualsClient.CONFIG;return s!=null&&s.enabled("notifications")&&switch(channel){case MODULE->s.enabled("notifyModules");case ROOM->s.enabled("notifyRooms");case UNO->s.enabled("notifyUno");case AUCTION->s.enabled("notifyAuction");case MEDIA->s.enabled("notifyMedia");case PLAYER->s.enabled("notifyPlayer");default->true;};}
    public static long duration(){return (long)(FreeVisualsClient.CONFIG.value("notificationDuration")*1_000_000_000L);}
    public static void tick(Minecraft c){var s=FreeVisualsClient.CONFIG;if(s==null)return;long now=System.nanoTime();PlayerAlerts.tick(c);Pending p;while((p=pending.poll())!=null)FEED.post(p.type,p.channel,p.title,p.body,p.action,now,allowed(p.channel),p.sound);
        if(!s.enabled("notifications"))FEED.hide();var started=FEED.advance(now,duration(),c.screen==null?3:1);started.stream().filter(e->e.sound()!=-2).max(Comparator.comparingInt(e->priority(e.type()))).ifPresent(e->sound(e.sound()>=0?Type.values()[e.sound()]:e.type(),false));
        var rooms=FreeVisualsClient.ROOMS;if(rooms!=null){boolean connected=rooms.connected();String status=rooms.status(),code=rooms.code();if(connected&&(!roomConnected||!code.equals(previousRoom)))post(Type.SUCCESS,Channel.ROOM,"Ты в комнате","Подключение установлено");else if(roomConnected&&!connected)post(status.startsWith("Не в комнате")?Type.INFO:Type.WARNING,Channel.ROOM,"Соединение с комнатой закрыто",status);
            if(!status.equals(previousRoomStatus)&&(status.contains("недоступен")||status.startsWith("Не удалось")))post(Type.ERROR,Channel.ROOM,"Ошибка комнаты",status);roomConnected=connected;previousRoomStatus=status;previousRoom=code;}
    }
    private static int priority(Type type){return switch(type){case ERROR->6;case INVITE->5;case WARNING->4;case TURN->3;case SUCCESS->2;default->1;};}
    public static int color(Type type){return switch(type){case SUCCESS->0xFF7ED8B1;case WARNING->0xFFF0C77F;case ERROR->0xFFF28E9B;case INVITE->0xFFAEBEFE;case TURN->0xFF92D8E6;default->0xFFD2D8E2;};}
    public static String typeName(Type type){return switch(type){case INFO->"Информация";case SUCCESS->"Успех";case WARNING->"Предупреждение";case ERROR->"Ошибка";case INVITE->"Приглашение";case TURN->"Твой ход";};}
    public static void sound(Type type,boolean test){var s=FreeVisualsClient.CONFIG;if(s==null)return;if((!test&&!s.enabled("notificationSounds"))||s.value("notificationVolume")<=0)return;long now=System.nanoTime();if(!test&&now-lastSound<240_000_000L)return;lastSound=now;var c=Minecraft.getInstance();if(c==null)return;String file=s.notificationFiles.getOrDefault(type.name(),"");if(file.matches("[a-f0-9-]{36}\\.(ogg|wav)")&&java.nio.file.Files.isRegularFile(dev.freevisuals.client.effects.CustomSounds.directory().resolve(file))){c.getSoundManager().play(new dev.freevisuals.client.effects.ImportedSound(file.substring(0,36),(float)s.value("notificationVolume")/100,1));return;}var event=SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("freevisuals","notify_"+type.name().toLowerCase(Locale.ROOT)));c.getSoundManager().play(SimpleSoundInstance.forUI(event,1,(float)s.value("notificationVolume")/100));}
    public static final float CARD_W=NotificationLayout.CARD_W,CARD_H=NotificationLayout.CARD_H,GAP=NotificationLayout.GAP;
    /** The editor and live toast use the exact same theme-aware surface, type and geometry. */
    private static void card(GlassRenderer r,float x,float y,Type type,String title,String body,int count,float progress){
        var s=FreeVisualsClient.CONFIG;int accent=0xFF000000|s.accent();float radius=Math.clamp((float)s.value("radius"),12,23);
        r.panel(x,y,CARD_W,CARD_H,radius,0);
        r.glass(x+13,y+24,36,36,12,.08f);WingLogo.draw(r,x+31,y+42,22,1,0,accent);
        r.solid(x+63,y+15,4,4,2,color(type));r.text(typeName(type).toUpperCase(Locale.ROOT),x+74,y+11,8.5f,0xFFD8CBE7);
        r.heading(r.fit(title+(count>1?" ×"+count:""),CARD_W-88,13),x+63,y+28,13,0xFFF1E7FA);
        r.text(r.fit(body,CARD_W-82,10.5f),x+63,y+51,10.5f,0xFFDDD0E9);
        r.text("×",x+CARD_W-25,y+12,12,0xAFDDD0E9);
        r.solid(x+63,y+CARD_H-12,CARD_W-80,2,1,0x18FFFFFF);
        r.solid(x+63,y+CARD_H-12,(CARD_W-80)*Math.clamp(progress,0,1),2,1,accent);
    }
    public static void preview(GlassRenderer r,float x,float y){card(r,x,y,Type.SUCCESS,"Уведомления FreeVisuals","Перетащи меня · колесо меняет размер",1,.72f);}
    public static void preset(int position){var s=FreeVisualsClient.CONFIG;double scale=s.placement(HudElement.NOTIFICATIONS).scale();HudPlacement p=switch(position){case 0->new HudPlacement(.98,.04,scale,1,0);case 1->new HudPlacement(.98,.9,scale,1,1);case 2->new HudPlacement(.5,.88,scale,.5,1);default->throw new IllegalArgumentException("Unknown position");};s.place(HudElement.NOTIFICATIONS,p);s.set("notificationPosition",position);FreeVisualsClient.safeSave();}
    public static String positionName(){var p=FreeVisualsClient.CONFIG.placement(HudElement.NOTIFICATIONS);if(Math.abs(p.x()-.98)<.002&&Math.abs(p.y()-.04)<.002)return "справа сверху";if(Math.abs(p.x()-.98)<.002&&Math.abs(p.y()-.9)<.002)return "справа снизу";if(Math.abs(p.x()-.5)<.002&&Math.abs(p.y()-.88)<.002)return "снизу по центру";return "своё в HUD";}
    public static void draw(GlassRenderer r){bounds.clear();var s=FreeVisualsClient.CONFIG;var c=Minecraft.getInstance();if(!s.enabled("notifications")||c.options.hideGui||c.screen instanceof dev.freevisuals.client.ui.HudEditorScreen||FEED.toasts().isEmpty())return;
        var toasts=FEED.toasts();var layout=NotificationLayout.resolve(s.placement(HudElement.NOTIFICATIONS),c.getWindow().getWidth(),c.getWindow().getHeight(),HudSystem.density(),toasts.size());float scale=layout.scale(),x=layout.bounds().x()/scale,top=layout.bounds().y()/scale;long now=System.nanoTime();r.begin(scale);r.capture((float)s.value("glassBlur"));int row=0;
        for(var toast:toasts){var e=toast.entry();double age=(now-toast.shown())/1e9,life=duration()/1e9;float fade=Math.clamp((float)Math.min(1,Math.min(age/.2,(life-age)/.28)),0,1);if(!s.enabled("animations"))fade=1;float y=top+(layout.upwards()?toasts.size()-1-row:row)*(CARD_H+GAP);y+=(1-fade)*8;
            r.opacity(fade);card(r,x,y,e.type(),e.title(),e.body(),e.count(),1-(float)Math.clamp(age/life,0,1));bounds.add(new Bounds(e.id(),x*scale,y*scale,CARD_W*scale,CARD_H*scale,e.action()));row++;
        }r.opacity(1);
    }
    public static boolean mouse(int button,int action){if(action!=1||button!=0&&button!=1)return false;var c=Minecraft.getInstance();if(c.screen==null||c.options.hideGui||c.screen instanceof dev.freevisuals.client.ui.HudEditorScreen)return false;double[] x={0},y={0};org.lwjgl.glfw.GLFW.glfwGetCursorPos(c.getWindow().handle(),x,y);float px=(float)(x[0]*c.getWindow().getWidth()/c.getWindow().getScreenWidth()),py=(float)(y[0]*c.getWindow().getHeight()/c.getWindow().getScreenHeight());for(var b:bounds)if(px>=b.x&&py>=b.y&&px<b.x+b.w&&py<b.y+b.h){FEED.dismiss(b.id);if(button==0&&px<b.x+b.w-32){if(b.action==Action.UNO)c.setScreen(new dev.freevisuals.client.uno.UnoScreen(c.screen));else if(b.action==Action.HISTORY)c.setScreen(new NotificationScreen(c.screen));}return true;}return false;}
    private Notifications(){}
}
