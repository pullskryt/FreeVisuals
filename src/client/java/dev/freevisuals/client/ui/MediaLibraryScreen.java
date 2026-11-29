package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.media.LocalMedia;
import dev.freevisuals.client.render.GlassRenderer;
import net.minecraft.client.gui.screens.Screen;
import java.util.*;

public final class MediaLibraryScreen extends VisualScreen {
 private int page;
 public MediaLibraryScreen(Screen parent){super(parent,"Фото / видео HUD");bindFeature("mediaHud");}
 protected void paint(GlassRenderer r){var s=FreeVisualsClient.CONFIG;toggle(r,"mediaHud","Все медиаэлементы","До 8 независимых фото, GIF или видео",28,108,628);button(r,"addMedia","Добавить медиа",676,120,256,44,()->{var slot=s.addMedia();if(slot!=null){save();minecraft.setScreen(new FeatureSettingsScreen(this,"mediaHud",slot));}},s.mediaSlots.size()<7);
  var entries=Arrays.stream(HudElement.values()).filter(HudElement::media).filter(s::hasMedia).toList();page=Math.min(page,Math.max(0,(entries.size()-1)/4));for(int i=0;i<4&&page*4+i<entries.size();i++){var slot=entries.get(page*4+i);var media=s.media(slot);float y=194+i*88;box(r,28,y,904,76);if(!LocalMedia.drawHud(slot,r,ox+41,oy+y+9,96,58))r.glass(ox+41,oy+y+9,96,58,10,0);text(r,r.fit(media.name(),420,15),156,y+10,15,TEXT);String file="Файл не выбран";try{if(!media.file().isBlank())file=java.nio.file.Path.of(media.file()).getFileName().toString();}catch(Exception ignored){}text(r,r.fit((s.mediaEnabled(slot)?"Вкл · ":"Выкл · ")+file,420,12),156,y+38,12,MUTED);button(r,"layout"+i,"Положение",598,y+20,140,36,()->minecraft.setScreen(new HudEditorScreen(this,slot)),true);button(r,"edit"+i,"Настроить",754,y+20,160,36,()->minecraft.setScreen(new FeatureSettingsScreen(this,"mediaHud",slot)),true);}
  button(r,"prev","Пред.",28,558,150,36,()->page=Math.max(0,page-1),page>0);button(r,"next","След.",194,558,150,36,()->page++, (page+1)*4<entries.size());text(r,"Каждый файл имеет свою позицию, размер и прозрачность",374,570,12,MUTED);
 }
}
