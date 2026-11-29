package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.ui.GlassScreen;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.*;

public final class HudSystem {
    public record Row(String label,String value,boolean active,net.minecraft.world.item.ItemStack icon) {public Row(String label,String value,boolean active){this(label,value,active,net.minecraft.world.item.ItemStack.EMPTY);}}
    public record Data(HudElement element,float width,float height,List<Row> rows) {}
    public record Placed(Data data,HudPlacement.Rect bounds,float scale) {}
    private static final int TEXT=0xFFF1E7FA,MUTED=0xFFDDD0E9;
    private static long modelPlacedAt;
    private static float modelX,modelY,modelScale;
    private static int accent(){return 0xFF000000|FreeVisualsClient.CONFIG.accent();}
    public static float density(){return Math.max(.75f,Math.min(2f,Minecraft.getInstance().getWindow().getHeight()/900f))*(float)FreeVisualsClient.CONFIG.value("hudScale")/100;}
    private static String tail(){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;StringBuilder out=new StringBuilder();
        if(s.enabled("fps"))out.append("  |  Fps ").append(c.getFps());
        if(s.enabled("ping")){String ping="--";if(c.player!=null&&c.getConnection()!=null){var info=c.getConnection().getPlayerInfo(c.player.getUUID());if(info!=null)ping=String.valueOf(info.getLatency());}out.append("  |  Ping ").append(ping);}
        if(s.enabled("timer"))out.append("  |  ").append(duration(FreeVisualsClient.sessionSeconds()));return out.toString();
    }
    private static String duration(long seconds){return String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);}
    public static Data data(GlassRenderer r,HudElement e,boolean editor){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;List<Row> rows=new ArrayList<>();
        switch(e){
            case NOTIFICATIONS->{return editor?new Data(e,dev.freevisuals.client.notifications.Notifications.CARD_W,dev.freevisuals.client.notifications.Notifications.CARD_H,List.of()):null;}
            case MEDIA,MEDIA_2,MEDIA_3,MEDIA_4,MEDIA_5,MEDIA_6,MEDIA_7,MEDIA_8->{float w=s.media(e).width();return new Data(e,w,w/dev.freevisuals.client.media.LocalMedia.aspect(e),List.of());}
            case ROOM->{var service=FreeVisualsClient.ROOMS;if(service!=null)for(var member:service.members()){int flags=(member.voice()?1:0)|(!member.muted()&&member.voice()?2:0)|(member.pvp()?4:0)|(member.speaking()?8:0);rows.add(new Row(dev.freevisuals.client.StreamerMode.displayName(member.name()),String.valueOf(flags),member.speaking()));}if(rows.isEmpty()){if(!editor)return null;rows.add(new Row("Участник","0",false));}return new Data(e,258,34+rows.size()*25,rows);}
            case CPS->{return new Data(e,66,31,List.of());}
            case TARGET->{if(!editor)return null;return TargetHud.available(true)?new Data(e,TargetHud.WIDTH,TargetHud.HEIGHT,List.of()):null;}
            case NEAR->{if(!editor)return null;int nearRows=Math.max(1,s.integer("nearRows"));return new Data(e,NearHud.WIDTH,NearHud.height(nearRows),List.of());}
            case MINI_INVENTORY->{return new Data(e,184,GuiStyles.inventoryHudHeight(),List.of());}
            case MINI_MODEL->{return new Data(e,MiniModel.WIDTH,MiniModel.HEIGHT,List.of());}
            case MUSIC->{return new Data(e,MusicHud.WIDTH,MusicHud.HEIGHT,List.of());}
            case WATERMARK->{rows.add(new Row("FreeVisuals",tail(),false));return new Data(e,r.textWidth("FreeVisuals"+rows.getFirst().value,12)+32+(s.enabled("logo")?29:0),43,rows);}
            case KEYSTROKES->{for(var key:new net.minecraft.client.KeyMapping[]{c.options.keyUp,c.options.keyLeft,c.options.keyDown,c.options.keyRight})rows.add(new Row(GlassScreen.keyName(KeyBindingHelper.getBoundKeyOf(key).getValue()),"",key.isDown()));return new Data(e,101,66+(s.enabled("keystrokesCpsLeft")||s.enabled("keystrokesCpsRight")?35:0),rows);}
            case COORDINATES->{String value=c.player==null?"X --   Y --   Z --":String.format(Locale.ROOT,"X %d   Y %d   Z %d",(int)Math.floor(c.player.getX()),(int)Math.floor(c.player.getY()),(int)Math.floor(c.player.getZ()));rows.add(new Row(value,"",false));return new Data(e,r.textWidth(value,12)+28,36,rows);}
            case ARMOR->{if(c.player!=null)for(var slot:new EquipmentSlot[]{EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET}){var stack=c.player.getItemBySlot(slot);if(stack.isEmpty())continue;String value=stack.isDamageableItem()?Math.round((1-stack.getDamageValue()/(double)stack.getMaxDamage())*100)+"%":"--";rows.add(new Row(stack.getHoverName().getString(),value,false,stack.copy()));}if(rows.isEmpty()){if(!editor)return null;rows.add(new Row("Нет экипировки","",false));}}
            case POTIONS->{if(c.player!=null)for(var effect:c.player.getActiveEffects()){int seconds=effect.getDuration()/20;String name=effect.getEffect().value().getDisplayName().getString()+(effect.getAmplifier()>0?" "+(effect.getAmplifier()+1):"");rows.add(new Row(name,effect.getDuration()<0?"∞":duration(seconds),false));}if(rows.isEmpty()){if(!editor)return null;rows.add(new Row("Нет активных эффектов","",false));}}
            case KEYBINDS->{for(var entry:s.featureBinds.entrySet())if(rows.size()<10)rows.add(new Row(Catalog.find(entry.getKey()).title(),GlassScreen.keyName(entry.getValue()),dev.freevisuals.client.input.FeatureBindings.enabled(s,entry.getKey())));if(s.enabled("freecam"))rows.add(new Row("Freecam",GlassScreen.keyName(s.freecamKey)+" · Toggle",dev.freevisuals.client.Freecam.active()));if(s.enabled("pearlBind"))rows.add(new Row("Жемчуг",GlassScreen.keyName(s.pearlKey),false));if(s.enabled("freelook")&&s.freelookKey>=0)rows.add(new Row("Freelook",GlassScreen.keyName(s.freelookKey)+" · Hold",dev.freevisuals.client.Freelook.active()));rows.add(new Row("Меню",GlassScreen.keyName(s.menuKey)+" · Toggle",c.screen instanceof GlassScreen));if(s.zoomKey>=0)rows.add(new Row("Zoom",GlassScreen.keyName(s.zoomKey)+" · "+(s.integer("zoomMode")==0?"Hold":"Toggle"),FreeVisualsClient.zooming()));if(s.watermarkKey>=0)rows.add(new Row("Ватермарка",GlassScreen.keyName(s.watermarkKey)+" · "+(s.integer("watermarkMode")==0?"Toggle":"Hold"),FreeVisualsClient.watermarkVisible()));}
        }
        return new Data(e,e==HudElement.KEYBINDS?248:236,31+rows.size()*29,rows);
    }
    public static List<Placed> layout(GlassRenderer r,boolean editor){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;float width=c.getWindow().getWidth(),height=c.getWindow().getHeight();List<Placed> result=new ArrayList<>();
        for(var element:HudElement.values()){
            if((element.media()?!s.hasMedia(element)||!s.mediaEnabled(element):!s.enabled(element.option))||element==HudElement.WATERMARK&&!editor&&!FreeVisualsClient.watermarkVisible())continue;
            var placement=s.placement(element);float scale=density()*(float)placement.scale();r.projection(scale);Data data=data(r,element,editor);if(data==null)continue;
            float fit=Math.min(1,Math.min((width-16)/(data.width*scale),(height-16)/(data.height*scale)));if(fit<1){scale*=fit*.99f;r.projection(scale);data=data(r,element,editor);}
            var bounds=placement.resolve(width,height,data.width*scale,data.height*scale);
            if(element==HudElement.MINI_MODEL&&!editor){long now=System.nanoTime();float dt=modelPlacedAt==0?1:(now-modelPlacedAt)/1e9f;modelPlacedAt=now;if(dt>.3f||!s.enabled("animations")){modelX=bounds.x();modelY=bounds.y();modelScale=scale;}else{modelX=Motion.approach(modelX,bounds.x(),24,dt);modelY=Motion.approach(modelY,bounds.y(),24,dt);modelScale=Motion.approach(modelScale,scale,24,dt);}scale=modelScale;modelX=Math.clamp(modelX,0,Math.max(0,width-data.width*scale));modelY=Math.clamp(modelY,0,Math.max(0,height-data.height*scale));bounds=new HudPlacement.Rect(modelX,modelY,data.width*scale,data.height*scale);}
            result.add(new Placed(data,bounds,scale));
        }
        return result;
    }
    public static void draw(GlassRenderer r){
        for(var widget:layout(r,false))HudTransitions.draw(r,widget,HudSystem::drawPlaced);
        HudTransitions.endGl(r);
        var c=Minecraft.getInstance();if((FreeVisualsClient.CONFIG.enabled("crosshair")||HitMarker.visible())&&c.screen==null&&c.options.getCameraType().isFirstPerson()){
            float scale=density();r.projection(scale);Crosshair.draw(r,c.getWindow().getWidth()/scale/2,c.getWindow().getHeight()/scale/2);
        }
    }
    public static void hide(GlassRenderer r){if(!HudTransitions.hasGl())return;r.begin(1);r.capture((float)FreeVisualsClient.CONFIG.value("glassBlur"));HudTransitions.endGl(r);}
    private static void cpsBox(GlassRenderer r,float x,float y,int count,boolean held){
        r.glass(x,y,31,31,8,held?.55f:0);
        r.centeredText(String.valueOf(count),x,y,31,18,10,held?accent():TEXT);
        r.centeredText("CPS",x,y+17,31,13,6.5f,MUTED);
    }
    public static void drawPlaced(GlassRenderer r,Placed widget){if(widget.data.element==HudElement.MUSIC)MusicHud.placed(widget);r.projection(widget.scale);drawData(r,widget.data,widget.bounds.x()/widget.scale,widget.bounds.y()/widget.scale);}
    public static float watermarkWidth(GlassRenderer r){return data(r,HudElement.WATERMARK,true).width;}
    public static void watermark(GlassRenderer r,float x,float y){drawData(r,data(r,HudElement.WATERMARK,true),x,y);}
    private static void drawData(GlassRenderer r,Data data,float x,float y){
        if(data.element==HudElement.MINI_INVENTORY||data.element==HudElement.TARGET||data.element==HudElement.NEAR)return;
        if(data.element==HudElement.NOTIFICATIONS){dev.freevisuals.client.notifications.Notifications.preview(r,x,y);return;}
        if(data.element.media()){float opacity=r.opacity();r.opacity(opacity*(float)FreeVisualsClient.CONFIG.media(data.element).opacity()/100);if(!dev.freevisuals.client.media.LocalMedia.drawHud(data.element,r,x,y,data.width,data.height)){r.glass(x,y,data.width,data.height,12,0);r.text(FreeVisualsClient.CONFIG.media(data.element).name()+" · добавь файл",x+14,y+18,11,0xFFDCC6EE);}r.opacity(opacity);return;}
        if(data.element==HudElement.MINI_MODEL){MiniModel.draw(r,x,y);return;}
        if(data.element==HudElement.MUSIC){MusicHud.draw(r,FreeVisualsClient.MUSIC==null?dev.freevisuals.client.media.MusicService.Snapshot.empty("Запусти музыку в системном плеере"):FreeVisualsClient.MUSIC.snapshot(),x,y);return;}
        var s=FreeVisualsClient.CONFIG;float w=data.width,h=data.height;
        if(data.element==HudElement.CPS){var client=Minecraft.getInstance();cpsBox(r,x,y,Clicks.count(true),client.mouseHandler.isLeftPressed());cpsBox(r,x+35,y,Clicks.count(false),client.mouseHandler.isRightPressed());return;}
        if(data.element==HudElement.ROOM){
            r.glass(x,y,w,h,16,0);r.text("Комната · "+data.rows.size(),x+12,y+9,10,accent());
            for(int i=0;i<data.rows.size();i++){var row=data.rows.get(i);float cy=y+39+i*25;int bits=Integer.parseInt(row.value);r.text(r.fit(row.label,w-101,10),x+12,r.centeredTop(row.label,cy-10,20,10),10,TEXT);
                for(int icon=0;icon<3;icon++)roomIcon(r,x+w-68+icon*24,cy,icon,(bits&(1<<icon))!=0,(bits&8)!=0);
            }return;
        }
        if(data.element==HudElement.KEYSTROKES){
            for(int i=0;i<4;i++){Row row=data.rows.get(i);float bx=x+(i==0?35:(i-1)*35),by=y+(i==0?0:35);r.glass(bx,by,31,31,8,row.active?.55f:0);r.centeredText(r.fit(row.label,25,10),bx,by,31,31,10,row.active?accent():TEXT);}
            boolean left=s.enabled("keystrokesCpsLeft"),right=s.enabled("keystrokesCpsRight");
            var client=Minecraft.getInstance();
            if(left&&right){cpsBox(r,x+17,y+70,Clicks.count(true),client.mouseHandler.isLeftPressed());cpsBox(r,x+52,y+70,Clicks.count(false),client.mouseHandler.isRightPressed());}
            else if(left)cpsBox(r,x+35,y+70,Clicks.count(true),client.mouseHandler.isLeftPressed());
            else if(right)cpsBox(r,x+35,y+70,Clicks.count(false),client.mouseHandler.isRightPressed());
            return;}

        r.glass(x,y,w,h,Math.min((float)s.value("radius"),h/2),0);
        if(data.element==HudElement.WATERMARK){float tx=x+16;if(s.enabled("logo")){Icons.wings(r,tx,y+(h-13)/2,23,accent());tx+=29;}float top=r.centeredTop("FreeVisuals"+data.rows.getFirst().value,y,h,12);r.text("FreeVisuals",tx,top,12,accent(),true);r.text(data.rows.getFirst().value,tx+r.textWidth("FreeVisuals",12),top,12,TEXT);return;}
        if(data.element==HudElement.COORDINATES){r.centeredText(data.rows.getFirst().label,x,y,w,h,12,TEXT);return;}
        r.text(data.element.title,x+13,y+8,10,accent());
        for(int i=0;i<data.rows.size();i++){Row row=data.rows.get(i);float rowY=y+28+i*29,top=r.centeredTop(row.label+row.value,rowY,27,10.5f),indent=row.icon.isEmpty()?0:25;float valueWidth=r.textWidth(row.value,10.5f);if(!row.icon.isEmpty())r.itemIcon(ItemIcons.get(row.icon),x+12,rowY+3,21);r.text(r.fit(row.label,w-36-valueWidth-indent,10.5f),x+13+indent,top,10.5f,TEXT);r.text(row.value,x+w-13-valueWidth,top,10.5f,row.active?accent():MUTED);}
    }
    private static void roomIcon(GlassRenderer r,float x,float y,int icon,boolean enabled,boolean speaking){int c=enabled?accent():0x6FC9B6D9;
        if(icon==0){r.solid(x-6,y-3,4,6,1,c);r.line(x-2,y-3,x+3,y-6,1.3f,c);r.line(x+3,y-6,x+3,y+6,1.3f,c);r.line(x+3,y+6,x-2,y+3,1.3f,c);r.line(x+6,y-3,x+7,y,1,c);r.line(x+7,y,x+6,y+3,1,c);}
        else if(icon==1){if(speaking){float pulse=.5f+.5f*(float)Math.sin(System.nanoTime()/1e8);r.solid(x-9,y-9,18,18,9,((int)(pulse*50)<<24)|(c&0xFFFFFF),1);}r.solid(x-2.5f,y-6,5,8,2.5f,c,1);r.line(x-5,y,x-5,y+3,1,c);r.line(x-5,y+3,x,y+5,1,c);r.line(x,y+5,x+5,y+3,1,c);r.line(x+5,y+3,x+5,y,1,c);r.line(x,y+5,x,y+8,1,c);}
        else {r.line(x-6,y-6,x+5,y+5,1.4f,c);r.line(x+6,y-6,x-5,y+5,1.4f,c);r.line(x-6,y+1,x-1,y+6,1.3f,c);r.line(x+6,y+1,x+1,y+6,1.3f,c);}
        if(!enabled)r.line(x-8,y+8,x+8,y-8,1,0xA29E8EAC);
    }
    private HudSystem(){}
}
