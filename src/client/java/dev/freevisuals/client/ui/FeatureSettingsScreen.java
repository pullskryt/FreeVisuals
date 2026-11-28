package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.HudElement;
import dev.freevisuals.client.media.LocalMedia;
import dev.freevisuals.client.render.GlassRenderer;
import net.minecraft.client.gui.screens.Screen;
import java.nio.file.*;
import java.util.List;

public final class FeatureSettingsScreen extends VisualScreen {
    private final String feature;private String status="";
    public FeatureSettingsScreen(Screen parent,String feature){super(parent,switch(feature){case "auctionWatch"->"Авточек аукциона";case "killEffects"->"Ролики эффекта убийства";default->"Фото / видео HUD";});this.feature=feature;var s=FreeVisualsClient.CONFIG;fieldValue("query",s.auctionQuery,128);fieldValue("title",s.auctionTitle,128);}
    private Path initial(){String value=feature.equals("killEffects")?FreeVisualsClient.CONFIG.skullFolder:FreeVisualsClient.CONFIG.mediaFile;try{if(value.isBlank())return null;Path p=Path.of(value);return Files.isDirectory(p)?p:p.getParent();}catch(Exception e){return null;}}
    public void select(Path p){try{if(feature.equals("killEffects")){if(!Files.isDirectory(p))throw new IllegalArgumentException("Выбери папку");FreeVisualsClient.CONFIG.skullFolder=p.toAbsolutePath().toString();status="Папка выбрана";}else{LocalMedia.open(p,false);FreeVisualsClient.CONFIG.mediaFile=p.toAbsolutePath().toString();FreeVisualsClient.CONFIG.set("mediaHud",1);status="Медиа выбрано";}save();}catch(Exception e){status=e.getMessage();}}
    protected void paint(GlassRenderer r){var s=FreeVisualsClient.CONFIG;
        if(feature.equals("auctionWatch")){box(r,28,108,552,440);heading(r,"Какой товар ищем?",50,130);field(r,"query","Слова из имени, описания или ID",50,180,508);field(r,"title","Часть названия окна аукциона",50,280,508);text(r,"Например: элитры починка",50,260,12,MUTED);button(r,"apply","Сохранить поиск",50,456,508,48,()->{s.auctionQuery=fields.get("query").value.strip();s.auctionTitle=fields.get("title").value.strip();save();status="Поиск сохранён";},true);toggle(r,"auctionWatch","Уведомления","Только по открытому аукциону",602,108,330);box(r,602,194,330,354);heading(r,"Как это работает",622,216);text(r,"1. Укажи товар и название окна",622,263,12,MUTED);text(r,"2. Открой аукцион на сервере",622,295,12,MUTED);text(r,"3. Получи сообщение и звук",622,327,12,MUTED);text(r,"Покупку подтверждаешь ты",622,391,12,TEXT);text(r,r.fit(status,280,12),622,474,12,MUTED);return;}
        boolean skull=feature.equals("killEffects");String value=skull?s.skullFolder:s.mediaFile;box(r,28,108,552,440);heading(r,skull?"Твоя папка с роликами":"Предпросмотр",50,130);r.glass(ox+50,oy+174,508,274,14,0);if(!skull&&!value.isEmpty()){if(!LocalMedia.drawHud(r,ox+58,oy+182,492,258))r.centeredText("Загрузка медиа…",ox+50,oy+174,508,274,15,MUTED);}else{r.centeredText(skull?"Случайный ролик при убийстве":"Добавь фото или видео",ox+50,oy+230,508,40,22,TEXT);r.centeredText("PNG / JPG / GIF / MP4",ox+50,oy+280,508,32,13,MUTED);r.centeredText("Файлы остаются на твоём компьютере",ox+50,oy+320,508,32,12,MUTED);}
        String name="Файл не выбран";try{if(!value.isBlank())name=Path.of(value).getFileName().toString();}catch(Exception ignored){}text(r,r.fit(name,508,15),50,469,15,TEXT);text(r,r.fit(status.isBlank()&&!skull?LocalMedia.status():status,508,12),50,504,12,MUTED);
        box(r,602,108,330,440);button(r,"browse",skull?"Выбрать папку":"Выбрать файл",622,130,290,48,()->minecraft.setScreen(new FilePickerScreen(this,skull,initial(),this::select)),true);
        if(!skull){toggle(r,"mediaHud","Показывать на HUD","Фото или видео поверх игры",622,202,290);range(r,"mediaWidth",622,304,290);range(r,"mediaOpacity",622,381,290);button(r,"layout","Положение на экране",622,470,290,42,()->minecraft.setScreen(new HudEditorScreen(this,HudElement.MEDIA)),!value.isBlank());}
        else{text(r,"PNG, JPG, GIF и MP4 (H.264)",622,218,13,MUTED);text(r,"Череп — обычный эмоджи",622,254,13,TEXT);text(r,"Внизу, над хотбаром",622,282,13,MUTED);}
        button(r,"remove","Убрать медиа",28,562,180,32,()->{if(skull)s.skullFolder="";else{s.mediaFile="";LocalMedia.clearHud();}status="Медиа убрано";save();},!value.isBlank());
    }
    @Override public void onFilesDrop(List<Path> files){if(!files.isEmpty())select(files.getFirst());}
    @Override public void onClose(){if(feature.equals("auctionWatch")){FreeVisualsClient.CONFIG.auctionQuery=fields.get("query").value.strip();FreeVisualsClient.CONFIG.auctionTitle=fields.get("title").value.strip();}super.onClose();}
}
