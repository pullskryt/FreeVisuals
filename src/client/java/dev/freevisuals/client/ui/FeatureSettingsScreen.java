package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.GuiStyles;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Text settings that do not fit numeric option cards. */
public final class FeatureSettingsScreen extends Screen {
 private final Screen parent;private final String feature;private EditBox first,second;private String status="";
 public FeatureSettingsScreen(Screen parent,String feature){super(Component.literal(switch(feature){case "auctionWatch"->"Авточек аукциона";case "killEffects"->"Видео для черепа";default->"Фото / видео HUD";}));this.parent=parent;this.feature=feature;}
 protected void init(){int x=width/2-190,y=height/2-115;var s=FreeVisualsClient.CONFIG;
  first=addRenderableWidget(new EditBox(font,x,y+42,380,24,Component.literal("Значение")));first.setMaxLength(2048);first.setValue(feature.equals("auctionWatch")?s.auctionQuery:feature.equals("killEffects")?s.skullFolder:s.mediaFile);
  if(feature.equals("auctionWatch")){second=addRenderableWidget(new EditBox(font,x,y+94,380,24,Component.literal("Заголовок аукциона")));second.setMaxLength(128);second.setValue(s.auctionTitle);}
  addRenderableWidget(Button.builder(Component.literal("Сохранить"),b->{if(feature.equals("auctionWatch")){s.auctionQuery=first.getValue().strip();s.auctionTitle=second.getValue().strip();s.set("auctionWatch",1);status="Поиск работает в открытом меню с этим заголовком";}else{try{var p=java.nio.file.Path.of(first.getValue()).toAbsolutePath().normalize();if(feature.equals("killEffects")){if(!java.nio.file.Files.isDirectory(p))throw new IllegalArgumentException("Нужна папка с PNG/JPG/GIF/MP4");s.skullFolder=p.toString();status="Папка сохранена · случайный ролик при убийстве";}else{dev.freevisuals.client.media.LocalMedia.open(p,false);s.mediaFile=p.toString();s.set("mediaHud",1);status="Загрузка медиа…";}}catch(Exception e){status=e.getMessage();return;}}FreeVisualsClient.safeSave();}).bounds(x,y+156,184,24).build());
  addRenderableWidget(Button.builder(Component.literal("Очистить"),b->{first.setValue("");if(feature.equals("killEffects"))s.skullFolder="";else if(feature.equals("mediaHud")){s.mediaFile="";dev.freevisuals.client.media.LocalMedia.clearHud();}else s.auctionQuery="";FreeVisualsClient.safeSave();status="Очищено";}).bounds(x+196,y+156,184,24).build());
  addRenderableWidget(Button.builder(Component.literal("Готово"),b->onClose()).bounds(x,y+190,380,24).build());
 }
 public void render(GuiGraphics g,int mx,int my,float dt){int x=width/2-190,y=height/2-115;g.fill(x-16,y-16,x+396,y+232,0xED161020);g.drawString(font,title,x,y,0xFFF0DCFF);g.drawString(font,feature.equals("auctionWatch")?"Слова из имени / описания / ID предмета":"Абсолютный путь к "+(feature.equals("killEffects")?"папке с роликами":"PNG, JPG, GIF или MP4 (H.264)"),x,y+25,0xFFCEB7DD);if(second!=null)g.drawString(font,"Часть заголовка меню аукциона",x,y+78,0xFFCEB7DD);else g.drawString(font,"Локальное медиа · видео без звука · без загрузки в сеть",x,y+81,0xFFCEB7DD);String text=feature.equals("mediaHud")?dev.freevisuals.client.media.LocalMedia.status():status;g.drawString(font,font.plainSubstrByWidth(text==null?"":text,378),x,y+132,0xFFE4C6FF);super.render(g,mx,my,dt);}
 public void onClose(){minecraft.setScreen(parent);}public boolean isPauseScreen(){return false;}
}
