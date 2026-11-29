package dev.freevisuals.client.ui;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.input.CustomCursor;
import dev.freevisuals.client.render.GlassRenderer;
import net.minecraft.client.gui.screens.Screen;
import java.util.Locale;
import java.nio.file.Path;

public final class CursorSettingsScreen extends VisualScreen {
 private String status="PNG сохраняет прозрачность · JPG и GIF тоже поддерживаются";
 public CursorSettingsScreen(Screen parent){super(parent,"Курсор мыши");bindFeature("customCursor");}
 public void select(Path file){status="Подготавливаю изображение…";java.util.concurrent.CompletableFuture.supplyAsync(()->{try{return CustomCursor.importImage(file);}catch(Exception e){throw new java.util.concurrent.CompletionException(e);}}).whenComplete((result,error)->minecraft.execute(()->{if(error!=null){status="Не удалось загрузить изображение";return;}var s=FreeVisualsClient.CONFIG;s.cursorFile=result.file();s.cursorName=result.name();s.set("customCursor",1);save();status="Курсор загружен: "+result.name();}));}
 protected void paint(GlassRenderer r){var s=FreeVisualsClient.CONFIG;box(r,28,108,552,466);heading(r,"Твой указатель",50,130);r.solid(ox+70,oy+197,234,285,16,0xFFE5E7EC);r.solid(ox+304,oy+197,234,285,16,0xFF181D28);r.itemIcon(CustomCursor.preview(),ox+176,oy+215,256);text(r,r.fit(s.cursorName.isBlank()?"Курсор FreeVisuals":s.cursorName,508,14),50,508,14,TEXT);text(r,r.fit(status,508,11),50,542,11,MUTED);
  toggle(r,"customCursor","Свой курсор","Меню, чат и экраны Minecraft",602,108,330);button(r,"file","Выбрать изображение",622,202,290,44,()->minecraft.setScreen(new FilePickerScreen(this,false,null,this::select,p->p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|gif)"),"Изображение курсора")),true);range(r,"cursorSize",622,277,290);range(r,"cursorHotspotX",622,355,290);range(r,"cursorHotspotY",622,433,290);button(r,"reset","Курсор FreeVisuals",622,524,290,40,()->{s.cursorFile="";s.cursorName="";save();},true);
 }
 @Override public void onFilesDrop(java.util.List<Path> files){if(!files.isEmpty())select(files.getFirst());}
}
