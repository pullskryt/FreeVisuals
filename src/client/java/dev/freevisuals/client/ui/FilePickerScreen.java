package dev.freevisuals.client.ui;

import dev.freevisuals.client.media.LocalMedia;
import dev.freevisuals.client.render.GlassRenderer;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;

/** In-client file selection: no typed absolute path and no OS-dialog dependency. */
public final class FilePickerScreen extends VisualScreen {
    private final java.util.function.Predicate<Path> accepted;private final Consumer<Path> choose;private final boolean folder;private Path directory,selected;private List<Path> entries=List.of();private int page;private String status="";private boolean loading;private long generation;
    public FilePickerScreen(Screen parent,boolean folder,Path initial,Consumer<Path> choose){this(parent,folder,initial,choose,LocalMedia::supported,folder?"Выбор папки с роликами":"Выбор фото или видео");}
    public FilePickerScreen(Screen parent,boolean folder,Path initial,Consumer<Path> choose,java.util.function.Predicate<Path> accepted,String title){super(parent,title);this.accepted=accepted;this.folder=folder;this.choose=choose;Path home=Path.of(System.getProperty("user.home"));directory=initial!=null&&Files.isDirectory(initial)?initial:Files.isDirectory(home.resolve("Downloads"))?home.resolve("Downloads"):home;fieldValue("path",directory.toString(),2048);load(directory);}
    private void load(Path next){directory=next.toAbsolutePath().normalize();fields.get("path").value=directory.toString();fields.get("path").cursor=fields.get("path").anchor=directory.toString().length();page=0;selected=null;loading=true;long ticket=++generation;java.util.concurrent.CompletableFuture.supplyAsync(()->{try(var files=Files.list(directory)){return files.filter(p->!p.getFileName().toString().startsWith(".")).filter(p->Files.isDirectory(p)||!folder&&accepted.test(p)).sorted(Comparator.<Path,Boolean>comparing(p->!Files.isDirectory(p)).thenComparing(p->p.getFileName().toString().toLowerCase(Locale.ROOT))).limit(2000).toList();}catch(Exception e){return List.<Path>of();}}).thenAccept(result->net.minecraft.client.Minecraft.getInstance().execute(()->{if(ticket==generation){entries=result;loading=false;status=result.isEmpty()?"В этой папке нет подходящих файлов":"";}}));}
    protected void paint(GlassRenderer r){
        field(r,"path","Текущая папка",28,103,744);button(r,"go","Открыть",786,128,146,44,()->{try{Path p=Path.of(fields.get("path").value);if(Files.isDirectory(p))load(p);else status="Папка не найдена";}catch(Exception e){status="Не удалось открыть путь";}},true);
        boolean audio=title.getString().toLowerCase(Locale.ROOT).contains("звук");String[] labels={"Домой","Загрузки",audio?"Музыка":"Изображения","Видео"},names={"","Downloads",audio?"Music":"Pictures","Videos"};for(int i=0;i<4;i++){Path path=Path.of(System.getProperty("user.home")).resolve(names[i]);button(r,"shortcut"+i,labels[i],28,194+i*48,156,38,()->load(path),Files.isDirectory(path));}button(r,"up","На уровень выше",28,398,156,40,()->load(directory.getParent()),directory.getParent()!=null);
        box(r,202,194,730,326);text(r,loading?"Загрузка…":folder?"Папки":"Папки и подходящие файлы",220,208,12,MUTED);
        for(int row=0;row<6&&page*6+row<entries.size();row++){Path p=entries.get(page*6+row);float y=238+row*44;boolean dir=Files.isDirectory(p);String label=(dir?"Папка   ":"Файл     ")+p.getFileName();boolean picked=p.equals(selected);if(picked)r.solid(ox+214,oy+y,706,39,9,0x20FFFFFF);button(r,"entry"+row,label,214,y,706,39,()->{if(dir)load(p);else selected=p;},true);}
        button(r,"prev","Предыдущие",202,534,150,38,()->page=Math.max(0,page-1),page>0);button(r,"next","Следующие",362,534,150,38,()->page++, (page+1)*6<entries.size());String target=folder?directory.getFileName()==null?directory.toString():directory.getFileName().toString():selected==null?"Выбери файл":selected.getFileName().toString();text(r,r.fit(status.isEmpty()?target:status,380,12),530,516,12,MUTED);button(r,"choose",folder?"Выбрать эту папку":"Использовать файл",626,534,306,38,()->{Path p=folder?directory:selected;if(p!=null){choose.accept(p);minecraft.setScreen(parent);}},folder||selected!=null);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){page=Math.clamp(page-(int)Math.signum(vertical),0,Math.max(0,(entries.size()-1)/6));return true;}
}
