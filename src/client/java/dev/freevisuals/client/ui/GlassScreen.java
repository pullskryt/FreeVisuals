package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.*;
import dev.freevisuals.client.render.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.DoubleConsumer;

public final class GlassScreen extends Screen {
    private static final float W=960,H=740,SIDE=197;
    private final Screen parent;
    private final Settings settings=FreeVisualsClient.CONFIG;
    private Catalog.Page page=Catalog.PAGES.get(0);
    private final List<Hit> hits=new ArrayList<>();
    private final Map<String,Float> springs=new HashMap<>();
    private float scale=1,mouseX,mouseY,x,y,navY,scroll,contentBottom,clipTop,clipBottom;
    private float open=0,pageProgress=1;
    private long previous=System.nanoTime(),lastPage=System.nanoTime(),closingAt;
    private boolean closing,saveModal,replaceName,clippingContent;
    private String name="Мой FreeVisuals",listening,message="ЛКМ — вкл / выкл · ПКМ — настройки";
    private Settings.Preset renaming;
    private DoubleConsumer dragging;
    private Option popup;
    private float popupX,popupY;
    private long screenshotFrames;
    private Modules.Module selectedModule;
    private float moduleScroll,moduleMaxScroll;
    private final List<ModuleHit> moduleHits=new ArrayList<>();
    private Option editingColor;
    private String colorHex="";
    private boolean replaceHex;
    private ChatBind editingMacro;
    private String macroText="";
    private int macroKey=-1;
    private boolean replaceMacro,suppressMacroChar;
    private boolean configOpen,replaceConfig=true;
    private String configText="",configStatus="Одна буква — одна функция. Все настройки внутри ключа.";
    private String search="";
    private boolean searchFocused,searchSelected;
    private List<Modules.Section> searchResults=List.of();
    private float searchX,searchY,searchW;
    private void search(String value){search=value.codePoints().filter(c->!Character.isISOControl(c)).limit(80).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();searchResults=search.isBlank()?List.of():ModuleSearch.results(search);scroll=scrollTarget=0;lastPage=System.nanoTime();}
    private boolean plainMenu(){return selectedModule==null&&editingColor==null&&editingMacro==null&&!saveModal&&!configOpen&&!importOpen&&listening==null&&popup==null;}
    private boolean resizing;
    private double resizeX,resizeY,resizeScale;
    private float visualMenuScale=Float.NaN,scrollTarget,moduleScrollTarget,frameDt=.016f;
    private final Map<String,Float> transitions=new HashMap<>();
    private final Set<String> hiding=new HashSet<>();
    private boolean importTotem;
    private boolean importOpen,importKill,importBusy,replaceImport;
    private volatile boolean fileDialogOpen;
    private String importPath="",importStatus="OGG / WAV / MP3 / MP4 · можно перетащить файл";
    private int importSequence;
    private java.util.concurrent.Future<?> importTask;
    private float progress(String layer){return transitions.getOrDefault(layer,0f);}
    private void hide(String layer){float[] rect=layerRects.get(layer);if(rect!=null)ClosingWindows.shatter(rect[0]*scale,rect[1]*scale,rect[2]*scale,rect[3]*scale);dragging=null;switch(layer){case "module"->selectedModule=null;case "color"->editingColor=null;case "macro"->{editingMacro=null;listening=null;}case "save"->saveModal=false;case "popup"->popup=null;case "import"->importOpen=false;case "config"->configOpen=false;}transitions.remove(layer);hiding.remove(layer);}
    private final Map<String,float[]> layerRects=new HashMap<>();
    private void rect(String key,float x,float y,float width,float height){layerRects.put(key,new float[]{x,y,width,height});}
    private void animate(float dt){
        for(String layer:List.of("module","color","macro","save","popup","import","config")){
            boolean active=switch(layer){case"module"->selectedModule!=null;case"color"->editingColor!=null;case"macro"->editingMacro!=null;case"save"->saveModal;case"import"->importOpen;case"config"->configOpen;default->popup!=null;};
            if(!active){transitions.remove(layer);hiding.remove(layer);continue;}
            float target=hiding.contains(layer)?0:1,value=settings.enabled("animations")?Motion.approach(progress(layer),target,target==0?23:19,dt):target;
            transitions.put(layer,value);
            if(target==0&&value<.015f){switch(layer){case"module"->selectedModule=null;case"color"->editingColor=null;case"macro"->{editingMacro=null;listening=null;}case"save"->saveModal=false;case"popup"->popup=null;case"import"->importOpen=false;case"config"->configOpen=false;}transitions.remove(layer);hiding.remove(layer);}
        }
    }
    private void layer(GlassRenderer r,String name){GlassShards.begin(name,hiding.contains(name));r.opacity(open*progress(name));}
    private final java.util.List<OptionBind> optionBinds=new java.util.ArrayList<>();
    private record OptionBind(String key,float x,float y,float w,float h){boolean contains(float a,float b){return a>=x&&a<x+w&&b>=y&&b<y+h;}}
    private record ModuleHit(float x,float y,float w,float h,Modules.Module module){boolean contains(float mx,float my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}}
    private record Hit(float x,float y,float w,float h,Runnable click,DoubleConsumer drag) {
        boolean contains(float mx,float my){return mx>=x&&mx<=x+w&&my>=y&&my<=y+h;}
    }
    public GlassScreen(Screen parent){super(Component.literal("FreeVisuals"));this.parent=parent;}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float delta){}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){if(minecraft.level==null)renderPanorama(g,delta);}
    @Override public void tick(){if(closing&&System.nanoTime()-closingAt>330_000_000L){FreeVisualsClient.safeSave();minecraft.setScreen(parent);}}
    @Override public void onClose(){if(configOpen){hide("config");return;}if(importOpen){cancelImport();return;}if(editingColor!=null){hide("color");commit();return;}if(popup!=null){hide("popup");return;}if(listening!=null){listening=null;return;}if(editingMacro!=null){hide("macro");return;}if(selectedModule!=null){hide("module");return;}if(saveModal){hide("save");return;}if(closing)return;FreeVisualsClient.safeSave();ClosingWindows.request(this,parent,x*scale,y*scale,W*scale,H*scale);}
    private int accent(){return 0xFF000000|settings.accent();}
    private void add(float x,float y,float w,float h,Runnable run){if(clippingContent){float top=Math.max(y,clipTop),bottom=Math.min(y+h,clipBottom);if(bottom<=top)return;y=top;h=bottom-top;}hits.add(new Hit(x,y,w,h,run,null));}
    private boolean hover(float x,float y,float w,float h){return mouseX>=x&&mouseX<=x+w&&mouseY>=y&&mouseY<=y+h;}
    private void changePage(Catalog.Page next){if(next.id().equals("rooms")){minecraft.setScreen(new RoomsScreen(this));return;}search("");searchFocused=false;page=next;scroll=scrollTarget=0;popup=null;listening=null;selectedModule=null;editingColor=null;lastPage=System.nanoTime();if(next.id().equals("presets"))settings.invalidatePresets();}
    private void commit(){message=FreeVisualsClient.safeSave()?"Настройки сохранены":"Не удалось сохранить настройки";}
    public void drawNative(GlassRenderer r){
        long now=System.nanoTime();float dt=Math.min(.05f,(now-previous)/1e9f);previous=now;frameDt=dt;animate(dt);
        if(Float.isNaN(visualMenuScale))visualMenuScale=(float)settings.value("menuScale");
        visualMenuScale=settings.enabled("animations")?Motion.approach(visualMenuScale,(float)settings.value("menuScale"),resizing?27:16,dt):(float)settings.value("menuScale");
        scale=Math.min(baseScale()*visualMenuScale/100,Math.min(minecraft.getWindow().getWidth()/(W+32),minecraft.getWindow().getHeight()/(H+32)));
        scroll=settings.enabled("animations")?Motion.approach(scroll,scrollTarget,18,dt):scrollTarget;moduleScroll=settings.enabled("animations")?Motion.approach(moduleScroll,moduleScrollTarget,20,dt):moduleScrollTarget;
        double[] px={0},py={0};GLFW.glfwGetCursorPos(minecraft.getWindow().handle(),px,py);mouseX=(float)(px[0]*minecraft.getWindow().getWidth()/minecraft.getWindow().getScreenWidth()/scale);mouseY=(float)(py[0]*minecraft.getWindow().getHeight()/minecraft.getWindow().getScreenHeight()/scale);
        float target=1;if(!closing)open+= (target-open)*Math.min(1,dt*(closing?15:11));if(!settings.enabled("animations"))open=target;
        float ease=1-(float)Math.pow(1-open,3);x=(minecraft.getWindow().getWidth()/scale-W)/2;y=(minecraft.getWindow().getHeight()/scale-H)/2+(1-ease)*130;
        hits.clear();moduleHits.clear();optionBinds.clear();r.begin(scale);r.capture((float)settings.value("glassBlur"));r.opacity(open);GlassShards.prune();GlassShards.begin("menu",closing);r.window(x,y,W,H,29);
        r.solid(x,y+64,W,1,.5f,0x24FFFFFF);r.solid(x+SIDE,y+65,1,H-65,.5f,0x18FFFFFF);
        Icons.wings(r,x+26,y+24,27,accent());r.heading("FreeVisuals",x+63,r.centeredTop("FreeVisuals",y,64,20),20,0xFFF6EFFF);r.text(dev.freevisuals.client.Edition.LEGIT?"LEGIT":"0.7 BETA",x+63+r.headingWidth("FreeVisuals",20)+12,r.centeredTop("0.7 ALPHA",y,64,9),9,0xC9EADCF5);r.text("MINECRAFT 1.21.11 / FABRIC",x+340,y+25,8,0xCFE4D4F1);
        button(r,x+W-375,y+17,122,31,"События · "+dev.freevisuals.client.notifications.Notifications.FEED.unread(),()->minecraft.setScreen(new dev.freevisuals.client.notifications.NotificationScreen(this)),-1);
        button(r,x+W-242,y+17,127,31,settings.profile,()->changePage(Catalog.PAGES.get(5)),5);
        button(r,x+W-104,y+17,84,31,keyName(settings.menuKey),this::onClose,7);
        button(r,x+23,y+H-162,31,25,"−",()->{settings.set("menuScale",settings.value("menuScale")-5);commit();},-1);r.centeredText(settings.integer("menuScale")+"%",x+59,y+H-162,60,25,10,0xFFE4CEEF);button(r,x+124,y+H-162,31,25,"+",()->{settings.set("menuScale",settings.value("menuScale")+5);commit();},-1);
        for(int i=0;i<3;i++)r.line(x+W-19+i*5,y+H-5,x+W-5,y+H-19+i*5,1,0x90DFC4F7);
        float ny=y+95;r.text("ПЕРСОНАЛИЗАЦИЯ",x+24,ny,8,0xD2DEC8EE);ny+=28;
        float desired=0;for(var p:Catalog.PAGES){if(p.extra()&&p.id().equals("theme")){ny+=23;r.text("ДОПОЛНИТЕЛЬНОЕ",x+24,ny,8,0xD2DEC8EE);ny+=28;}if(p==page)desired=ny;ny+=50;}
        if(navY==0)navY=desired;navY=settings.enabled("animations")?Motion.approach(navY,desired,15,dt):desired;r.glass(x+12,navY,SIDE-24,44,14,.45f);
        ny=y+123;for(var p:Catalog.PAGES){if(p.id().equals("theme"))ny+=51;float yy=ny;if(hover(x+12,yy,SIDE-24,44)&&p!=page)r.solid(x+12,yy,SIDE-24,44,14,0x08FFFFFF);Icons.draw(r,p.icon(),x+24,yy+13,p==page?accent():0xFFDCCCEB);String title=p.title();float font=title.length()>21?10:11;r.text(title,x+51,r.centeredTop(title,yy,44,font),font,p==page?0xFFF4E1FF:0xFFE4D9EE);if(p==page)r.solid(x+SIDE-27,yy+20,4,4,2,accent());add(x+12,yy,SIDE-24,44,()->changePage(p));ny+=50;}
        Icons.wings(r,x+25,y+H-107,25,0xB3000000|settings.accent());r.text("Свобода в деталях.",x+25,y+H-71,10,0xCFE0C9EF);r.text(settings.integer("uiStyle")==1?"IOS OLD / FREEVISUALS":"LIQUID GLASS / FREEVISUALS",x+25,y+H-46,6.5f,0xBFCAB3DC);
        float mainX=x+SIDE+24,mainW=W-SIDE-48;
        r.text((page.extra()?"ДОПОЛНИТЕЛЬНОЕ":"ПЕРСОНАЛИЗАЦИЯ")+" / "+page.title().toUpperCase(Locale.ROOT),mainX,y+88,7.5f,0xDDE4CEEF);
        r.heading(page.title(),mainX,y+106,26,0xFFF8F1FF);r.text(page.subtitle(),mainX,y+146,10,0xFFDDCDEB);
        button(r,x+W-120,y+108,96,31,"Сбросить",()->{if(page.id().equals("binds")){settings.menuKey=GLFW.GLFW_KEY_RIGHT_SHIFT;settings.zoomKey=GLFW.GLFW_KEY_C;settings.watermarkKey=GLFW.GLFW_KEY_V;settings.freelookKey=GLFW.GLFW_KEY_LEFT_ALT;settings.freecamKey=GLFW.GLFW_KEY_G;settings.pearlKey=-102;FreeVisualsClient.syncKeys();}else settings.resetPage(page);commit();},-1);
        float previewY=y+179;r.panel(mainX,previewY,mainW,92,20,0);r.text("ИГРОВОЙ КАДР",mainX+17,previewY+12,7.5f,0xD7F1DFFF);r.solid(mainX+mainW-52,previewY+18,4,4,2,accent());r.text("LIVE",mainX+mainW-42,previewY+12,7.5f,0xD7F1DFFF);
        HudSystem.watermark(r,mainX+16,previewY+30);r.text(r.fit(minecraft.player==null?"Войди в мир для игровых данных":"Живые данные Minecraft",mainW-200,9),mainX+17,previewY+76,9,0xDDE2CEEE);
        button(r,mainX+mainW-168,previewY+62,151,27,"Редактор HUD",()->{listening=null;popup=null;minecraft.setScreen(new HudEditorScreen(this));},2);
        searchX=mainX;searchY=y+284;searchW=mainW;
        float focus=settings.enabled("animations")?Motion.approach(springs.getOrDefault("searchFocus",0f),searchFocused?1:0,18,dt):(searchFocused?1:0);springs.put("searchFocus",focus);
        r.glass(searchX,searchY,searchW,32,13,.1f+focus*.35f);
        r.solid(searchX+13,searchY+9,10,10,5,0xDCDDC3EF,1.2f);r.line(searchX+21,searchY+17,searchX+26,searchY+22,1.2f,0xDCDDC3EF);
        String queryText=search.isEmpty()?"Поиск по всем функциям · Ctrl+F":search;
        r.scissor(searchX+36,searchY+3,searchW-102,27);
        if(searchFocused&&searchSelected&&!search.isEmpty())r.solid(searchX+35,searchY+6,Math.min(searchW-103,r.textWidth(search,11)+3),20,4,0x50440000|settings.accent());
        float overflow=search.isEmpty()?0:Math.max(0,r.textWidth(search,11)-(searchW-111));
        r.text(queryText,searchX+36-overflow,r.centeredTop(queryText,searchY,32,11),11,search.isEmpty()?0xBDCAB6DC:0xFFF5E9FF);
        if(searchFocused&&!searchSelected&&(now/500_000_000L)%2==0)r.solid(searchX+37+r.textWidth(search,11)-overflow,searchY+9,1,14,.5f,accent());
        r.endScissor();
        if(!search.isBlank())r.centeredText(Integer.toString(searchResults.stream().mapToInt(v->v.modules().size()).sum()),searchX+searchW-60,searchY,25,32,9,0xD9DDC6EF);
        add(searchX,searchY,searchW-32,32,()->{searchFocused=true;});
        if(!search.isEmpty())button(r,searchX+searchW-30,searchY+4,25,24,"×",()->{search("");searchSelected=false;searchFocused=true;},-1);
        clipTop=y+330;clipBottom=y+H-73;pageProgress=settings.enabled("animations")?Math.min(1,(now-lastPage)/320_000_000f):1;float shift=(1-pageProgress)*9;
        r.scissor(mainX-2,clipTop,mainW+4,clipBottom-clipTop);r.opacity(open*(.35f+.65f*pageProgress));clippingContent=true;
        contentBottom=clipTop;
        if(!search.isBlank())drawModules(r,mainX,clipTop-scroll+shift,mainW,dt);
        else if(page.id().equals("binds"))drawBinds(r,mainX,clipTop-scroll+shift,mainW);
        else if(page.id().equals("presets"))drawPresets(r,mainX,clipTop-scroll+shift,mainW);
        else drawModules(r,mainX,clipTop-scroll+shift,mainW,dt);
        r.endScissor();clippingContent=false;r.opacity(open);
        r.solid(mainX,y+H-62,mainW,1,.5f,0x16FFFFFF);r.solid(mainX,y+H-38,4,4,2,accent());r.text(r.fit(message,mainW-220,10),mainX+12,y+H-46,10,0xFFE5D2F2);
        button(r,x+W-205,y+H-54,181,36,"Сохранить пресет",()->{saveModal=true;renaming=null;name=settings.profile.equals("FreeVisuals")?"Мой FreeVisuals":settings.profile;replaceName=true;},6);
        if(selectedModule!=null){drawModulePanel(r,dt);if(hiding.contains("module"))GlassShards.finish("module",x*scale,y*scale,W*scale,H*scale,1-progress("module"));}
        if(popup!=null){drawPopup(r);if(hiding.contains("popup"))GlassShards.finish("popup",x*scale,y*scale,W*scale,H*scale,1-progress("popup"));}
        if(editingColor!=null){drawColorPicker(r);if(hiding.contains("color"))GlassShards.finish("color",x*scale,y*scale,W*scale,H*scale,1-progress("color"));}
        if(editingMacro!=null){drawMacroModal(r);if(hiding.contains("macro"))GlassShards.finish("macro",x*scale,y*scale,W*scale,H*scale,1-progress("macro"));}
        if(saveModal){drawSaveModal(r);if(hiding.contains("save"))GlassShards.finish("save",x*scale,y*scale,W*scale,H*scale,1-progress("save"));}
        if(importOpen){drawImport(r);if(hiding.contains("import"))GlassShards.finish("import",x*scale,y*scale,W*scale,H*scale,1-progress("import"));}
        if(configOpen){drawConfigKey(r);if(hiding.contains("config"))GlassShards.finish("config",x*scale,y*scale,W*scale,H*scale,1-progress("config"));}
        if(closing)GlassShards.finish("menu",x*scale,y*scale,W*scale,H*scale,(System.nanoTime()-closingAt)/330_000_000f);
        if(System.getProperty("freevisuals.test.capture")!=null&&++screenshotFrames==80)NativeSmoke.captureAndStop(minecraft);
    }
    private void button(GlassRenderer r,float bx,float by,float bw,float bh,String text,Runnable click,int icon){
        boolean over=hover(bx,by,bw,bh);String hoverKey="hover:"+text+":"+icon;float hoverValue=settings.enabled("animations")?Motion.approach(springs.getOrDefault(hoverKey,0f),over?1:0,18,frameDt):(over?1:0);springs.put(hoverKey,hoverValue);float dx=0,dy=0;if(over&&settings.enabled("magnetic")){dx=(mouseX-bx-bw/2)*.035f;dy=(mouseY-by-bh/2)*.07f;}
        r.glass(bx+dx,by+dy,bw,bh,bh/2,.1f+hoverValue*.55f);float font=icon>=0&&bw<105?9:10.5f;
        if(icon>=0){Icons.draw(r,icon,bx+11+dx,by+(bh-16)/2+dy,0xFFE9D3FB);String label=r.fit(text,bw-46,font);r.text(label,bx+35+dx,r.centeredTop(label,by+dy,bh,font),font,0xFFF1E1FC);}
        else r.centeredText(r.fit(text,bw-16,font),bx+dx,by+dy,bw,bh,font,0xFFF1E1FC);
        add(bx,by,bw,bh,click);
    }
    private float baseScale(){return Math.max(.3f,Math.min(1.7f,Math.min(minecraft.getWindow().getWidth()/(W+70),minecraft.getWindow().getHeight()/(H+70))));}
    private void drawGroup(GlassRenderer r,Catalog.Group group,float gx,float gy,float gw,float dt){
        float height=46;for(var o:group.options())height+=o.kind()==Option.Kind.RANGE?56:46;height=Math.max(selectedModule==null?337:0,height+6);contentBottom=Math.max(contentBottom,gy+height+scroll);r.panel(gx,gy,gw,height,21,0);r.text(group.name(),gx+18,gy+16,12,0xFFF5E9FE);float rowY=gy+46;
        for(var o:group.options()){float rh=o.kind()==Option.Kind.RANGE?56:46;if(rowY+rh>clipTop&&rowY<clipBottom){float labelWidth=gw-(o.kind()==Option.Kind.CHOICE?151:88);r.text(r.fit(o.title(),labelWidth,11),gx+18,o.kind()==Option.Kind.RANGE?rowY+8:o.hint().isEmpty()?r.centeredTop(o.title(),rowY,rh,11):rowY+11,11,0xFFF0E3F9);if(!o.hint().isEmpty())r.text(r.fit(o.hint(),o.kind()==Option.Kind.RANGE?gw-36:labelWidth,9),gx+18,rowY+29,9,0xE5E3D1F1);if(o.kind()==Option.Kind.TOGGLE){optionBinds.add(new OptionBind(o.key(),gx+10,Math.max(rowY,clipTop),gw-20,Math.max(0,Math.min(rowY+rh,clipBottom)-Math.max(rowY,clipTop))));float bx=gx+gw-48,by=rowY+(rh-18)/2;float target=settings.enabled(o.key())?1:0;float value=springs.getOrDefault(o.key(),target);value=settings.enabled("animations")?Motion.approach(value,target,19,dt):target;springs.put(o.key(),value);r.glass(bx,by,30,18,9,value*.9f);r.solid(bx+3+value*11,by+3,12,12,6,0xF2F7EDFF);addClipped(gx+10,rowY,gw-20,rh,()->{settings.toggle(o.key());commit();});}
            else if(o.kind()==Option.Kind.CHOICE){String text=o.choices().get(settings.integer(o.key()));float bx=gx+gw-116;r.glass(bx,rowY+8,100,29,14,hover(bx,rowY+8,100,29)?.6f:0);r.centeredText(r.fit(text,73,10.5f),bx+3,rowY+8,78,29,10.5f,0xFFF1E2FF);r.centeredText("v",bx+80,rowY+8,16,29,9,0xCEDCC6EC);float yy=rowY+42;addClipped(bx,rowY+8,100,34,()->{popup=o;popupX=bx;popupY=Math.min(yy,y+H-o.choices().size()*31-20);});}
            else if(o.kind()==Option.Kind.COLOR){float bx=gx+gw-128;r.solid(bx,rowY+16,18,18,6,0xFF000000|settings.integer(o.key()));button(r,bx+24,rowY+10,88,30,String.format("#%06X",settings.integer(o.key())),()->openColor(o),-1);}
            else{float rx=gx+18,rw=gw-36,ry=rowY+43;double v=settings.value(o.key());float targetT=(float)((v-o.min())/(o.max()-o.min()));String sk="slider:"+o.key();float t=settings.enabled("animations")?Motion.approach(springs.getOrDefault(sk,targetT),targetT,dragging!=null?36:20,frameDt):targetT;springs.put(sk,t);String value=format(o,v);r.text(value,gx+gw-18-r.textWidth(value,9),rowY+8,9,0xFFE2C3F7);r.solid(rx,ry,rw,2,1,0x3DFFFFFF);r.solid(rx,ry,rw*t,2,1,accent());r.solid(rx+rw*t-5,ry-4,10,10,5,accent());DoubleConsumer set=mx->{settings.set(o.key(),o.min()+Math.max(0,Math.min(1,(mx-rx)/rw))*(o.max()-o.min()));message="Применяется в игре";};if(ry+10>clipTop&&ry-12<clipBottom)hits.add(new Hit(rx,Math.max(clipTop,ry-12),rw,Math.min(clipBottom,ry+14)-Math.max(clipTop,ry-12),()->{},set));}
            r.solid(gx+18,rowY+rh-1,gw-36,.7f,.3f,0x14FFFFFF);}rowY+=rh;}
    }
    private void addClipped(float bx,float by,float bw,float bh,Runnable action){float top=Math.max(by,clipTop),bottom=Math.min(by+bh,clipBottom);if(bottom>top)add(bx,top,bw,bottom-top,action);}
    private void openModule(Modules.Module module){openModuleContent(module);if(minecraft.screen instanceof VisualScreen screen)screen.bindFeature(module.key());}
    private void openModuleContent(Modules.Module module){if(module.key().equals("customCursor")){minecraft.setScreen(new CursorSettingsScreen(this));return;}if(EffectPreviewScreen.supports(module.key())){searchFocused=false;popup=null;minecraft.setScreen(new EffectPreviewScreen(this,module));return;}if(module.key().equals("notifications")){minecraft.setScreen(new dev.freevisuals.client.notifications.NotificationScreen(this));return;}searchFocused=false;if(module.key().equals("mediaHud")){minecraft.setScreen(new MediaLibraryScreen(this));return;}if(module.key().equals("auctionWatch")){minecraft.setScreen(new FeatureSettingsScreen(this,module.key()));return;}if(module.key().equals("uno")){minecraft.setScreen(new dev.freevisuals.client.uno.UnoScreen(this));return;}if(module.key().equals("online")){minecraft.setScreen(new OnlineSettingsScreen(this));return;}if(module.key().equals("fakePlayer")){minecraft.setScreen(new FakePlayerScreen(this));return;}if(module.key().equals("discordPresence")){PresenceSettingsScreen.open(this);return;}if(module.key().equals("streamerMode")){StreamerSettingsScreen.open(this);return;}selectedModule=module;moduleScroll=moduleScrollTarget=0;hiding.remove("module");transitions.put("module",0f);popup=null;}
    private void drawModules(GlassRenderer r,float bx,float by,float bw,float dt){
        float yy=by,cw=(bw-14)/2;
        if(search.isBlank()&&page.id().equals("theme")){
            button(r,bx,yy,154,35,"Liquid Glass",()->{settings.set("uiStyle",0);commit();},5);
            button(r,bx+166,yy,142,35,"Ios Old",()->{settings.set("uiStyle",1);commit();},2);
            button(r,bx+320,yy,151,35,"Свой цвет",()->openColor(Catalog.find("accentColor")),4);yy+=60;
        }
        var sections=search.isBlank()?Modules.forPage(page.id()):searchResults;
        if(sections.isEmpty()&&!search.isBlank()){r.centeredText("Ничего не найдено",bx,yy+15,bw,30,14,0xFFF2E6FF);r.centeredText("Попробуй название функции или её настройки",bx,yy+48,bw,24,10,0xCDDCC5EF);}
        for(var section:sections){
            r.text(section.title(),bx+3,yy+2,8,0xDAD9C6EC);yy+=26;int index=0;
            for(var module:section.modules()){
                float cx=bx+(index%2)*(cw+14),cy=yy+(index/2)*66;index++;
                if(cy+58<=clipTop||cy>=clipBottom)continue;
                var root=module.root();boolean toggle=root.kind()==Option.Kind.TOGGLE,active=toggle?settings.enabled(root.key()):true;
                boolean over=hover(cx,cy,cw,58);String hk="card:"+root.key();float hv=settings.enabled("animations")?Motion.approach(springs.getOrDefault(hk,0f),over?1:0,16,dt):(over?1:0);springs.put(hk,hv);r.panel(cx,cy,cw,58,18,(active?.16f:0)+hv*.23f);
                Icons.draw(r,module.icon(),cx+14,cy+12,active?accent():0xCBBEADC9);
                String cardTitle=r.fit(root.title(),cw-123,12);r.text(cardTitle,cx+41,r.centeredTop(cardTitle,cy+6,28,12),12,0xFFF6ECFE);
                r.text(r.fit(root.hint().isEmpty()?"ПКМ — настройки":root.hint(),cw-32,9),cx+14,cy+33,8.5f,0xDCE0CEED);
                float sx=cx+cw-49,sy=cy+12;
                if(toggle){float target=active?1:0,value=springs.getOrDefault(root.key(),target);value=settings.enabled("animations")?Motion.approach(value,target,19,dt):target;springs.put(root.key(),value);r.glass(sx,sy,30,18,9,value*.8f);r.solid(sx+3+value*11,sy+3,12,12,6,active?accent():0xFFCDBFD8);}
                else{r.centeredText("···",sx-3,sy-2,36,24,15,accent());}
                add(cx,cy,cw,58,()->{if(toggle){settings.toggle(root.key());commit();dev.freevisuals.client.notifications.Notifications.module(root.title(),settings.enabled(root.key()));}else openModule(module);});
                float top=Math.max(cy,clipTop),bottom=Math.min(cy+58,clipBottom);moduleHits.add(new ModuleHit(cx,top,cw,bottom-top,module));
                // A visible secondary target also opens the same parameters with LMB.
                add(cx+cw-81,cy+7,25,28,()->openModule(module));r.line(cx+cw-72,cy+17,cx+cw-67,cy+21,1.2f,0xDDDFCBF0);r.line(cx+cw-67,cy+21,cx+cw-72,cy+25,1.2f,0xDDDFCBF0);
            }
            yy+=(float)Math.ceil(section.modules().size()/2.0)*66+17;
        }
        contentBottom=yy+scroll;
    }
    private void drawModulePanel(GlassRenderer r,float dt){
        hits.clear();optionBinds.clear();layer(r,"module");r.solid(x,y,W,H,29,0x50000000);
        var module=selectedModule;var root=module.root();var options=module.options();
        float body=options.isEmpty()?67:options.stream().map(o->o.kind()==Option.Kind.RANGE?56:46).reduce(46,Integer::sum)+8;
        boolean extra=java.util.List.of("mediaHud","auctionWatch","killEffects","uno").contains(module.key());boolean music=module.key().equals("musicPlayer"),totem=module.key().equals("totemEffect"),sound=module.key().equals("effectSounds")||totem;float ph=Math.min(630,body+181+(sound?142:0)+(music||extra?78:0)),pw=442,bx=x+(W-pw)/2,by=y+(H-ph)/2+(1-progress("module"))*18;
        rect("module",bx,by,pw,ph);r.panel(bx,by,pw,ph,25,.1f);Icons.draw(r,module.icon(),bx+21,by+23,accent());r.heading(r.fit(root.title(),pw-115,20),bx+49,r.centeredTop(root.title(),by+15,32,20),20,0xFFF7EEFF);
        r.text(r.fit(root.hint(),pw-44,10),bx+22,by+51,10,0xDDDDC9ED);
        button(r,bx+pw-52,by+16,32,29,"×",()->{hide("module");popup=null;},-1);
        button(r,bx+22,by+76,pw-44,29,"Бинд: "+keyName(settings.featureBinds.getOrDefault(module.key(),-1)),()->minecraft.setScreen(new FeatureBindScreen(this,module.key())),-1);
        float oldTop=clipTop,oldBottom=clipBottom,oldContent=contentBottom;boolean oldClipping=clippingContent;
        clipTop=by+116;clipBottom=by+ph-63-(sound?139:0)-(music||extra?78:0);clippingContent=true;r.scissor(bx+12,clipTop,pw-24,clipBottom-clipTop);
        if(!options.isEmpty()){
            drawGroup(r,new Catalog.Group("ПАРАМЕТРЫ",options),bx+12,clipTop-moduleScroll,pw-24,dt);
            moduleMaxScroll=Math.max(0,body-(clipBottom-clipTop));moduleScroll=Math.clamp(moduleScroll,0,moduleMaxScroll);moduleScrollTarget=Math.clamp(moduleScrollTarget,0,moduleMaxScroll);
        }else{moduleMaxScroll=0;r.centeredText("Дополнительных параметров нет",bx+20,clipTop,pw-40,50,11,0xDEDDC7ED);}
        r.endScissor();clippingContent=false;
        if(moduleMaxScroll>0){float bh=clipBottom-clipTop,thumb=Math.max(28,bh*bh/(bh+moduleMaxScroll));r.solid(bx+pw-8,clipTop+(bh-thumb)*moduleScroll/moduleMaxScroll,2,thumb,1,0x8ACDA2F8);}
        clipTop=oldTop;clipBottom=oldBottom;contentBottom=oldContent;clippingContent=oldClipping;
        if(totem){r.text(r.fit("Тотем: "+(settings.customTotemName.isEmpty()?"встроенный звук":settings.customTotemName),pw-44,9),bx+22,by+ph-173,9,0xE8DDCAE9);button(r,bx+22,by+ph-148,190,29,"Импорт звука тотема",()->{openImport(false);importTotem=true;},-1);button(r,bx+224,by+ph-148,195,29,"Прослушать",()->{if(minecraft.player!=null)dev.freevisuals.client.effects.TotemEffects.play(minecraft.player.getX(),minecraft.player.getY(),minecraft.player.getZ());},-1);}
        else if(sound){
            r.text(r.fit("Удар: "+(settings.customHitName.isEmpty()?"не выбран":settings.customHitName),pw-44,9),bx+22,by+ph-192,9,0xE8DDCAE9);
            r.text(r.fit("Убийство: "+(settings.customKillName.isEmpty()?"не выбран":settings.customKillName),pw-44,9),bx+22,by+ph-173,9,0xE8DDCAE9);
            button(r,bx+22,by+ph-148,190,29,"Импорт удара",()->openImport(false),-1);button(r,bx+224,by+ph-148,195,29,"Импорт убийства",()->openImport(true),-1);
            button(r,bx+22,by+ph-108,190,29,"Прослушать удар",()->dev.freevisuals.client.effects.EffectSounds.play(false),-1);button(r,bx+224,by+ph-108,195,29,"Прослушать убийство",()->dev.freevisuals.client.effects.EffectSounds.play(true),-1);
        }
        if(extra){button(r,bx+22,by+ph-103,pw-44,29,module.key().equals("uno")?"Открыть UNO":"Настроить",()->minecraft.setScreen(module.key().equals("uno")?new dev.freevisuals.client.uno.UnoScreen(this):new FeatureSettingsScreen(this,module.key())),-1);}

        if(music){
            String musicHint=FreeVisualsClient.MUSIC==null?"Системный плеер ещё не готов":FreeVisualsClient.MUSIC.controlStatus();
            r.text(r.fit(musicHint,pw-44,9),bx+22,by+ph-124,9,0xDDDDC9ED);
            String[] labels={"Предыдущий","Пауза / играть","Следующий"};
            for(int i=0;i<3;i++){var command=dev.freevisuals.client.media.MusicTransport.Command.values()[i];button(r,bx+22+i*134,by+ph-103,128,29,labels[i],()->{if(FreeVisualsClient.MUSIC==null||!FreeVisualsClient.MUSIC.command(command))message="Включи Music Player; команда должна поддерживаться плеером";},-1);}
            r.text("На HUD: открой чат и нажми на стрелку",bx+22,by+ph-65,8.5f,0xC9DDC9ED);
        }
        button(r,bx+22,by+ph-47,126,30,"Сбросить",()->{settings.set(root.key(),root.initial());for(var o:options)settings.set(o.key(),o.initial());commit();},-1);
        if(root.kind()==Option.Kind.TOGGLE)button(r,bx+pw-173,by+ph-47,151,30,settings.enabled(root.key())?"Включено":"Выключено",()->{settings.toggle(root.key());commit();dev.freevisuals.client.notifications.Notifications.module(root.title(),settings.enabled(root.key()));},-1);
        else button(r,bx+pw-132,by+ph-47,110,30,"Готово",()->{hide("module");commit();},-1);
        r.opacity(open);
    }
    private void openColor(Option option){editingColor=option;colorHex=String.format("%06X",settings.integer(option.key()));replaceHex=true;popup=null;transitions.put("color",0f);hiding.remove("color");}
    private void openImport(boolean kill){importOpen=true;importTotem=false;importKill=kill;importPath="";replaceImport=true;importStatus="OGG / WAV / MP3 / MP4 · Ctrl+V или перетащи файл";transitions.put("import",0f);hiding.remove("import");}
    private void cancelImport(){importSequence++;if(importTask!=null)importTask.cancel(true);importBusy=false;hide("import");}
    private void browseSound(){
        if(fileDialogOpen||importBusy)return;fileDialogOpen=true;
        java.util.concurrent.CompletableFuture.runAsync(()->{try{String chosen=org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("Choose sound",importPath.isBlank()?null:importPath,(org.lwjgl.PointerBuffer)null,null,false);if(chosen!=null)minecraft.execute(()->{if(importOpen){importPath=chosen;replaceImport=true;}});}finally{fileDialogOpen=false;}});
    }
    private void importSound(){
        if(importBusy)return;final java.nio.file.Path source;try{source=java.nio.file.Path.of(importPath.strip().replaceAll("^\"|\"$",""));}catch(Exception e){importStatus="Проверь путь к файлу";return;}
        importBusy=true;importStatus="Импорт и проверка аудио…";int token=++importSequence;boolean kill=importKill,totem=importTotem;
        importTask=java.util.concurrent.CompletableFuture.runAsync(()->{try{var result=dev.freevisuals.client.effects.CustomSounds.importFile(source);minecraft.execute(()->{if(token!=importSequence)return;if(totem){settings.customTotemSound=result.file();settings.customTotemName=result.name();settings.set("totemSoundStyle",2);}else if(kill){settings.customKillSound=result.file();settings.customKillName=result.name();}else{settings.customHitSound=result.file();settings.customHitName=result.name();}if(!totem)settings.set("soundPack",3);importBusy=false;hide("import");commit();});}catch(Exception e){minecraft.execute(()->{if(token==importSequence){importBusy=false;importStatus="Не удалось импортировать: "+e.getMessage();}});}});
    }
    private void drawImport(GlassRenderer r){
        hits.clear();layer(r,"import");r.solid(x,y,W,H,27,0x65000000);float bx=x+W/2-236,by=y+H/2-145+(1-progress("import"))*18;
        rect("import",bx,by,472,290);r.panel(bx,by,472,290,24,.1f);r.heading(importTotem?"Свой звук тотема":importKill?"Свой звук убийства":"Свой звук удара",bx+23,by+19,22,0xFFF6EDFF);r.text("Полный путь к аудиофайлу",bx+24,by+73,10,0xFFDDC8EF);
        r.glass(bx+23,by+97,426,43,12,.1f);r.text(r.fit(importPath+((System.nanoTime()/500_000_000L)%2==0?"|":""),402,12),bx+35,by+109,12,0xFFF6E9FF);add(bx+23,by+97,426,43,()->replaceImport=true);
        r.text(r.fit(importStatus,426,9),bx+24,by+158,9,0xFFE8CEE9);
        if(!importBusy){button(r,bx+23,by+212,119,32,fileDialogOpen?"Открывается…":"Обзор…",this::browseSound,-1);button(r,bx+306,by+212,143,32,"Импортировать",this::importSound,-1);}
        button(r,bx+159,by+212,130,32,importBusy?"Отменить":"Назад",this::cancelImport,-1);r.opacity(open);
    }
    @Override public void onFilesDrop(List<java.nio.file.Path> files){if(!files.isEmpty()){if(!importOpen)openImport(false);importPath=files.getFirst().toString();replaceImport=true;}}
    private void setColor(int color){settings.set(editingColor.key(),color&0xFFFFFF);if(editingColor.key().equals("accentColor"))settings.set("customAccent",1);if(editingColor.key().equals("wingsColor"))settings.set("wingsAccent",0);if(editingColor.key().equals("mantleTrim"))settings.set("mantleAccent",0);if(editingColor.key().equals("petFaceColor"))settings.set("petAccent",0);if(editingColor.key().equals("worldMusicColor"))settings.set("worldMusicAccent",0);if(editingColor.key().equals("hatColor"))settings.set("hatAccent",0);colorHex=String.format("%06X",color&0xFFFFFF);}
    private void drawColorPicker(GlassRenderer r){
        hits.clear();layer(r,"color");r.solid(x,y,W,H,29,0x70000000);float bx=x+W/2-200,by=y+H/2-196+(1-progress("color"))*18,w=400;rect("color",bx,by,400,392);
        r.panel(bx,by,w,392,26,.1f);r.heading(editingColor.title(),bx+23,by+18,23,0xFFF8EEFF);
        int color=settings.integer(editingColor.key());r.solid(bx+24,by+65,80,62,16,0xFF000000|color);
        r.text("HEX · нажми и введи цвет",bx+120,by+66,10,0xFFDDC7EF);r.glass(bx+118,by+88,258,39,12,.1f);
        r.text("#"+colorHex+((System.nanoTime()/500_000_000L)%2==0?"|":""),bx+132,by+96,15,0xFFF6E8FF);add(bx+118,by+88,258,39,()->replaceHex=true);
        for(int i=0;i<3;i++){
            int component=i,shift=(2-i)*8,value=(color>>shift)&255;float sy=by+155+i*51,sx=bx+57,sw=286;
            r.text(new String[]{"R","G","B"}[i],bx+25,sy-7,12,0xFFF0DCFF);r.text(String.valueOf(value),bx+350,sy-7,11,0xFFEAD7F7);
            r.solid(sx,sy,sw,4,2,0x45574760);r.solid(sx,sy,sw*value/255f,4,2,new int[]{0xFFFF7493,0xFF91E7B3,0xFF91AEFF}[i]);r.solid(sx+sw*value/255f-6,sy-4,12,12,6,0xFFF2E8FF);
            DoubleConsumer change=mx->{int v=Math.clamp((int)Math.round((mx-sx)/sw*255),0,255),c=settings.integer(editingColor.key());setColor((c&~(255<<((2-component)*8)))|(v<<((2-component)*8)));};hits.add(new Hit(sx-6,sy-12,sw+12,27,()->{},change));
        }
        int[] palette={0xBD86FF,0xA69AFF,0xFF82C5,0x7DD3FC,0x83EAB0,0xFFD18C,0xFF7979,0xF4EDFF};for(int i=0;i<palette.length;i++){int c=palette[i];float px=bx+25+i*44;r.solid(px,by+304,32,25,8,0xFF000000|c);add(px,by+301,32,31,()->setColor(c));}
        button(r,bx+254,by+345,121,30,"Готово",()->{hide("color");commit();},-1);
        r.text("RGB / HEX · Ctrl+V — вставить",bx+24,by+353,9,0xDADBC4ED);
        r.opacity(open);
    }
    private String format(Option option,double v){String k=option.key();String suffix=k.equals("zoomFactor")?"x":k.endsWith("Life")||k.endsWith("Duration")?" мс":k.startsWith("crosshair")||k.equals("radius")||k.equals("glassBlur")?" px":Set.of("brightness","hitParticleCount","particleDensity","particleRadius","chunkHeight").contains(k)?"":"%";return (v==Math.rint(v)?Long.toString(Math.round(v)):String.format(Locale.ROOT,"%.2f",v))+suffix;}
    private void drawPopup(GlassRenderer r){
        layer(r,"popup");float py0=popupY-(1-progress("popup"))*7,height=popup.choices().size()*31+10,visible=height*progress("popup");rect("popup",popupX,py0,112,height);
        r.scissor(popupX-4,py0,120,visible);r.panel(popupX-3,py0,115,height,14,.2f);
        for(int i=0;i<popup.choices().size();i++){int choice=i;float py=py0+5+i*31;if(hover(popupX,py,109,29))r.solid(popupX,py,109,29,10,0x16FFFFFF);r.text(popup.choices().get(i),popupX+9,py+6,11,0xFFF7ECFF);if(py+29<=py0+visible)add(popupX,py,109,29,()->{settings.set(popup.key(),choice);hide("popup");commit();});}
        r.endScissor();r.opacity(open);
    }
    private void drawBinds(GlassRenderer r,float bx,float by,float bw){
        float cw=(bw-14)/2;r.glass(bx,by,cw,471,21,0);r.glass(bx+cw+14,by,cw,471,21,0);r.text("Назначения",bx+18,by+16,13,0xFFF2E5FC);
        String[] ids={"menu","zoom","watermark","freelook","freecam","pearl"},labels={"Меню FreeVisuals","Zoom","Ватермарка","Freelook","Freecam","Жемчуг"};for(int i=0;i<ids.length;i++){String id=ids[i];if(dev.freevisuals.client.Edition.LEGIT&&List.of("freelook","freecam","pearl").contains(id))continue;int code=switch(id){case"menu"->settings.menuKey;case"zoom"->settings.zoomKey;case"freelook"->settings.freelookKey;case"freecam"->settings.freecamKey;case"pearl"->settings.pearlKey;default->settings.watermarkKey;};float yy=by+53+i*67;r.text(r.fit(labels[i],cw-132,11),bx+18,r.centeredTop(labels[i],yy,31,11),11,0xFFF0E3F9);button(r,bx+cw-108,yy,91,31,id.equals(listening)?"Нажми…":keyName(code),()->listening=id,-1);
            if(id.equals("menu"))r.text("Toggle",bx+18,yy+36,9,0xDDE3CFF1);else if(id.equals("pearl")||id.equals("freecam"))r.text(id.equals("pearl")?"Нажатие · мышь / колесо / клавиша":"Toggle · свободный полёт",bx+18,yy+36,9,0xDDE3CFF1);else if(id.equals("freelook"))r.text("Hold · свободная камера",bx+18,yy+36,9,0xDDE3CFF1);else{String mode=id.equals("zoom")?"zoomMode":"watermarkMode";boolean hold=id.equals("zoom")?settings.integer(mode)==0:settings.integer(mode)==1;button(r,bx+18,yy+34,79,24,hold?"Hold":"Toggle",()->{settings.set(mode,1-settings.integer(mode));commit();},-1);}}
        float xx=bx+cw+32;r.text("Клавиатура",xx,by+16,13,0xFFF2E5FC);String[] tips={"Esc — отменить назначение","Del — убрать назначение","Hold — работает, пока держишь клавишу","Toggle — включается одним нажатием","Камера и жемчуг — назначения здесь"};for(int i=0;i<tips.length;i++)r.text(r.fit(tips[i],cw-36,10),xx,by+66+i*30,10,0xFFE5D0F3);
        if(dev.freevisuals.client.Edition.LEGIT){r.text("LEGIT · игровые макросы вырезаны",bx+18,by+490,12,0xFFE6D1F5);return;}
        float my=by+489,mh=83+Math.max(1,settings.chatBinds.size())*56;r.glass(bx,my,bw,mh,21,0);r.text("Кастомные бинды и макросы",bx+18,my+17,14,0xFFF2E5FC);
        button(r,bx+bw-144,my+12,126,30,"+ Добавить",()->{if(settings.chatBinds.size()>=32){message="Максимум 32 макроса";return;}editMacro(ChatBind.create(-1,""));},-1);
        r.text("Физические клавиши · одно нажатие — одно сообщение · вне открытых экранов",bx+18,my+48,9,0xDDE5CFF1);
        if(settings.chatBinds.isEmpty())r.text("Например: G → /home",bx+18,my+88,11,0xFFE6D1F5);
        for(int i=0;i<settings.chatBinds.size();i++){
            var bind=settings.chatBinds.get(i);float ry=my+76+i*56;
            r.text(r.fit(bind.message(),bw-210,11),bx+18,ry+12,11,0xFFF2E3FC);
            button(r,bx+bw-190,ry+3,63,30,keyName(bind.key()),()->{editMacro(bind);listening="macroDraft";},-1);
            button(r,bx+bw-118,ry+3,64,30,"Изм.",()->editMacro(bind),-1);
            button(r,bx+bw-46,ry+3,28,30,"×",()->{settings.chatBinds.removeIf(b->b.id().equals(bind.id()));commit();},-1);
        }
        contentBottom=my+mh+scroll;
    }
    private void editMacro(ChatBind bind){editingMacro=bind;hiding.remove("macro");transitions.put("macro",0f);macroKey=bind.key();macroText=bind.message();replaceMacro=true;popup=null;}
    private void saveMacro(){
        ChatBind bind=new ChatBind(editingMacro.id(),macroKey,macroText);
        if(bind.message().isBlank()||bind.message().equals("/")){message="Введи команду или сообщение";return;}
        if(settings.conflicts("macro:"+bind.id(),bind.key())){message="Клавиша уже назначена";return;}
        settings.chatBinds.removeIf(b->b.id().equals(bind.id()));settings.chatBinds.add(bind);hide("macro");listening=null;commit();
    }
    private void drawMacroModal(GlassRenderer r){
        hits.clear();layer(r,"macro");r.solid(x,y,W,H,29,0x70000000);float bx=x+W/2-225,by=y+H/2-163+(1-progress("macro"))*18,w=450;rect("macro",bx,by,450,326);
        r.panel(bx,by,w,326,25,.1f);r.heading("Чат-макрос",bx+24,by+20,24,0xFFF8EEFF);r.text("Клавиша",bx+24,by+77,11,0xFFEBD6F8);
        button(r,bx+301,by+66,124,32,"macroDraft".equals(listening)?"Нажми…":keyName(macroKey),()->listening="macroDraft",-1);
        r.text("Команда или сообщение",bx+24,by+121,11,0xFFEBD6F8);r.glass(bx+23,by+145,w-46,51,14,.1f);
        r.text(r.fit(macroText+((System.nanoTime()/500_000_000L)%2==0?"|":""),w-72,13),bx+36,by+160,13,0xFFF4E7FF);add(bx+23,by+145,w-46,51,()->replaceMacro=true);
        r.text("G → /home · раскладка клавиатуры не влияет",bx+24,by+213,10,0xE2DFC5EF);
        button(r,bx+24,by+267,112,33,"Отмена",()->{hide("macro");listening=null;},-1);button(r,bx+w-155,by+267,131,33,"Сохранить",this::saveMacro,-1);r.opacity(open);
    }
    public static String keyName(int key){if(key<=-100&&key>=-107)return "MOUSE "+(-key-99);if(key==-110)return "WHEEL UP";if(key==-111)return "WHEEL DOWN";if(key>=GLFW.GLFW_KEY_A&&key<=GLFW.GLFW_KEY_Z||key>=GLFW.GLFW_KEY_0&&key<=GLFW.GLFW_KEY_9)return Character.toString((char)key);if(key>=GLFW.GLFW_KEY_F1&&key<=GLFW.GLFW_KEY_F25)return"F"+(key-GLFW.GLFW_KEY_F1+1);return switch(key){case GLFW.GLFW_KEY_RIGHT_SHIFT->"R SHIFT";case GLFW.GLFW_KEY_LEFT_SHIFT->"L SHIFT";case GLFW.GLFW_KEY_LEFT_CONTROL->"L CTRL";case GLFW.GLFW_KEY_RIGHT_CONTROL->"R CTRL";case GLFW.GLFW_KEY_LEFT_ALT->"L ALT";case GLFW.GLFW_KEY_RIGHT_ALT->"R ALT";case GLFW.GLFW_KEY_INSERT->"INSERT";case GLFW.GLFW_KEY_DELETE->"DEL";case GLFW.GLFW_KEY_TAB->"TAB";case GLFW.GLFW_KEY_SPACE->"SPACE";case GLFW.GLFW_KEY_UP->"↑";case GLFW.GLFW_KEY_DOWN->"↓";case GLFW.GLFW_KEY_LEFT->"←";case GLFW.GLFW_KEY_RIGHT->"→";case GLFW.GLFW_KEY_UNKNOWN->"--";case GLFW.GLFW_KEY_APOSTROPHE->"'";case GLFW.GLFW_KEY_COMMA->",";case GLFW.GLFW_KEY_MINUS->"-";case GLFW.GLFW_KEY_PERIOD->".";case GLFW.GLFW_KEY_SLASH->"/";case GLFW.GLFW_KEY_SEMICOLON->";";case GLFW.GLFW_KEY_EQUAL->"=";case GLFW.GLFW_KEY_LEFT_BRACKET->"[";case GLFW.GLFW_KEY_RIGHT_BRACKET->"]";case GLFW.GLFW_KEY_BACKSLASH->"\\";case GLFW.GLFW_KEY_GRAVE_ACCENT->"`";default->"KEY "+key;};}
    private void drawPresets(GlassRenderer r,float bx,float by,float bw){
        r.panel(bx,by,bw,65,17,0);r.text("ОФЛАЙН-КОНФИГ",bx+16,by+12,8,0xFFE5CEF5);r.text("Поделись ключом — все параметры внутри",bx+16,by+31,9,0xFFD7C4E6);
        button(r,bx+bw-304,by+16,143,31,"Скопировать ключ",()->{minecraft.keyboardHandler.setClipboard(ConfigKey.encode(settings));message="Ключ скопирован";},-1);
        button(r,bx+bw-152,by+16,136,31,"Импорт по ключу",()->{configText="";replaceConfig=true;configStatus="Вставь ключ. Текущие настройки заменятся после применения.";configOpen=true;},-1);by+=79;
        record Card(String name,String description,Runnable apply,Settings.Preset saved){}
        List<Card> cards=new ArrayList<>();cards.add(new Card("FreeVisuals","Стекло и мягкий сиреневый неон",()->{settings.resetAll();settings.profile="FreeVisuals";commit();},null));cards.add(new Card("Minimal","Только главная информация",()->{settings.resetAll();settings.set("fps",0);settings.set("ping",0);settings.set("glow",20);settings.profile="Minimal";commit();},null));cards.add(new Card("Afterglow","Свет, цвет и плавное движение",()->{settings.resetAll();settings.set("glow",95);settings.set("motionBlurEnabled",1);settings.set("motionBlur",65);settings.set("saturation",120);settings.profile="Afterglow";commit();},null));for(var p:settings.presets())cards.add(new Card(p.name(),"Твоя сохранённая конфигурация",()->{settings.apply(p.data());settings.migrateHud(minecraft.getWindow().getWidth(),minecraft.getWindow().getHeight());FreeVisualsClient.syncKeys();commit();},p));
        float cw=(bw-26)/3;for(int i=0;i<cards.size();i++){Card card=cards.get(i);float cx=bx+i%3*(cw+13),cy=by+i/3*168;if(cy+156<clipTop||cy>clipBottom)continue;r.glass(cx,cy,cw,155,19,settings.profile.equals(card.name)?.3f:0);Icons.wings(r,cx+cw/2-15,cy+24,30,accent());r.text(r.fit(card.name,cw-30,12),cx+15,cy+66,12,0xFFF3E7FC);r.text(r.fit(card.description,cw-30,9),cx+15,cy+90,9,0xDDDFC8EE);button(r,cx+14,cy+115,95,27,settings.profile.equals(card.name)?"Применён":"Применить",card.apply,-1);if(card.saved!=null){button(r,cx+cw-91,cy+115,42,27,"Имя",()->{renaming=card.saved;saveModal=true;name=card.name;replaceName=true;},-1);button(r,cx+cw-43,cy+115,28,27,"x",()->{try{settings.deletePreset(card.saved);message="Пресет удалён";}catch(Exception e){message="Не удалось удалить пресет";}},-1);}}
        contentBottom=by+(float)Math.ceil(cards.size()/3.0)*168+scroll;
    }
    private void pasteConfigKey(){
        String paste=minecraft.keyboardHandler.getClipboard(),next=(replaceConfig?"":configText)+paste;
        if(next.length()>ConfigKey.MAX_LENGTH){configStatus="Ключ слишком длинный";return;}configText=next;replaceConfig=false;configStatus="Ключ вставлен. Нажми «Применить».";
    }
    private void applyConfigKey(){
        com.google.gson.JsonObject decoded;
        try{decoded=ConfigKey.decode(configText);}catch(IllegalArgumentException error){configStatus=error.getMessage();return;}
        var previous=settings.snapshot();
        try{settings.apply(decoded);settings.save();FreeVisualsClient.syncKeys();hide("config");message="Конфиг применён: "+settings.profile;}
        catch(RuntimeException error){settings.apply(previous);configStatus="Не удалось сохранить конфиг. Прежние настройки восстановлены.";FreeVisualsClient.LOG.error("Offline config import failed",error);}
    }
    private void drawConfigKey(GlassRenderer r){
        hits.clear();layer(r,"config");r.solid(x,y,W,H,29,0x50000000);float bx=x+W/2-254,by=y+H/2-155+(1-progress("config"))*18;
        rect("config",bx,by,508,310);r.panel(bx,by,508,310,24,.1f);r.text("БЕЗ СЕРВЕРА",bx+25,by+21,8,accent());r.heading("Импорт конфига",bx+25,by+41,24,0xFFF6E9FF);
        r.text("Вставь ключ FreeVisuals · Ctrl+V",bx+25,by+82,10,0xFFDDC9EF);r.glass(bx+24,by+107,460,94,13,replaceConfig?.35f:0);
        if(configText.isBlank())r.text("FV1|A=…|B=…",bx+36,by+120,10,0xFFBBA5CD);
        else{String rest=configText.replaceAll("[\\r\\n]","");for(int line=0;line<4&&!rest.isEmpty();line++){String shown=r.fit(rest,432,9);r.text(shown,bx+36,by+119+line*18,9,0xFFEFE1FA);int consumed=shown.endsWith("…")?shown.length()-1:shown.length();rest=rest.substring(Math.min(rest.length(),Math.max(1,consumed)));}}
        r.text(r.fit(configStatus,460,9),bx+25,by+215,9,0xFFE2C8F6);add(bx+24,by+107,460,94,()->replaceConfig=true);
        button(r,bx+24,by+254,118,33,"Вставить",()->{replaceConfig=true;pasteConfigKey();},-1);button(r,bx+247,by+254,102,33,"Отмена",()->hide("config"),-1);button(r,bx+358,by+254,126,33,"Применить",this::applyConfigKey,-1);r.opacity(open);
    }
    private void drawSaveModal(GlassRenderer r){
        hits.clear();layer(r,"save");r.solid(x,y,W,H,29,0x50000000);float bx=x+W/2-182,by=y+H/2-133+(1-progress("save"))*18;rect("save",bx,by,364,266);r.glass(bx,by,364,266,26,.1f);r.text("ТВОЯ КОНФИГУРАЦИЯ",bx+25,by+22,9,0xDDE7CFF8);r.text(renaming==null?"Сохранить стиль.":"Имя пресета.",bx+25,by+43,25,0xFFF8EFFF);r.text("Название пресета",bx+25,by+100,11,0xFFE6CFF4);r.glass(bx+24,by+127,316,43,14,.1f);r.scissor(bx+30,by+127,304,43);r.text(r.fit(name+((System.nanoTime()/500_000_000L)%2==0?"|":""),290,14),bx+36,by+127+(43-r.lineHeight(14))/2,14,0xFFF6E9FF);r.endScissor();button(r,bx+135,by+205,92,33,"Отмена",()->hide("save"),-1);button(r,bx+235,by+205,105,33,"Сохранить",this::savePreset,-1);r.opacity(open);
    }
    private void savePreset(){try{if(renaming==null)settings.savePreset(name);else settings.renamePreset(renaming,name);hide("save");renaming=null;message="Пресет сохранён";}catch(Exception e){message="Не удалось сохранить: "+e.getMessage();FreeVisualsClient.LOG.error("Preset save failed",e);}}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){if("pearl".equals(listening)){settings.pearlKey=-100-event.button();listening=null;commit();return true;}
        if(closing)return true;mouseX=(float)(event.x()*minecraft.getWindow().getWidth()/width/scale);mouseY=(float)(event.y()*minecraft.getWindow().getHeight()/height/scale);
        if(event.button()==1)return clickAt(1,mouseX,mouseY);
        if(event.button()!=0)return super.mouseClicked(event,doubled);
        if(selectedModule==null&&editingColor==null&&editingMacro==null&&!saveModal&&!configOpen&&hover(x+W-27,y+H-27,27,27)){resizing=true;resizeX=event.x()*minecraft.getWindow().getWidth()/width;resizeY=event.y()*minecraft.getWindow().getHeight()/height;resizeScale=settings.value("menuScale");return true;}
        return clickAt(0,mouseX,mouseY);
    }
    boolean clickAt(int button,float mx,float my){
        mouseX=mx;mouseY=my;
        if(plainMenu()&&!hover(searchX,searchY,searchW,32))searchFocused=false;
        if(!hiding.isEmpty())return true;
        if(button==1){if(importOpen||configOpen)return true;if(selectedModule!=null){for(var hit:optionBinds)if(hit.contains(mouseX,mouseY)){minecraft.setScreen(new FeatureBindScreen(this,hit.key()));return true;}return true;}if(editingColor!=null||editingMacro!=null||saveModal)return true;for(var hit:moduleHits)if(hit.contains(mouseX,mouseY)){UiSounds.click();openModule(hit.module);return true;}return true;}
        if(popup!=null&&!saveModal&&(mouseX<popupX-3||mouseX>popupX+112||mouseY<popupY||mouseY>popupY+popup.choices().size()*31+10)){hide("popup");return true;}
        for(int i=hits.size()-1;i>=0;i--){Hit hit=hits.get(i);if(hit.contains(mouseX,mouseY)){try{UiSounds.click();if(hit.drag!=null){dragging=hit.drag;dragging.accept(mouseX);}else hit.click.run();}catch(RuntimeException error){message="Действие не выполнено; смотри лог";FreeVisualsClient.LOG.error("UI action failed",error);}return true;}}
        popup=null;return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){if(resizing){double px=event.x()*minecraft.getWindow().getWidth()/width,py=event.y()*minecraft.getWindow().getHeight()/height;settings.set("menuScale",resizeScale+((px-resizeX)/W+(py-resizeY)/H)/baseScale()*100);return true;}if(dragging!=null){dragging.accept((float)(event.x()*minecraft.getWindow().getWidth()/width/scale));return true;}return false;}
    @Override public boolean mouseReleased(MouseButtonEvent event){if(resizing||dragging!=null){resizing=false;dragging=null;commit();}return true;}
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){if("pearl".equals(listening)&&vertical!=0){settings.pearlKey=vertical>0?-110:-111;listening=null;commit();return true;}if(FreeVisualsClient.down(GLFW.GLFW_KEY_LEFT_CONTROL)||FreeVisualsClient.down(GLFW.GLFW_KEY_RIGHT_CONTROL)){settings.set("menuScale",settings.value("menuScale")+vertical*3);commit();return true;}if(editingColor!=null||saveModal||editingMacro!=null||importOpen||configOpen||popup!=null)return true;if(selectedModule!=null){moduleScrollTarget=Math.clamp(moduleScrollTarget-(float)vertical*30,0,moduleMaxScroll);return true;}scrollTarget=Math.max(0,Math.min(Math.max(0,contentBottom-clipBottom),scrollTarget-(float)vertical*30));return true;}
    @Override public boolean keyPressed(KeyEvent event){
        int key=event.key();if(!hiding.isEmpty())return true;
        if(configOpen){
            if(key==GLFW.GLFW_KEY_ESCAPE)hide("config");else if(key==GLFW.GLFW_KEY_ENTER)applyConfigKey();
            else if(key==GLFW.GLFW_KEY_A&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)replaceConfig=true;
            else if(key==GLFW.GLFW_KEY_V&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)pasteConfigKey();
            else if(key==GLFW.GLFW_KEY_C&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)minecraft.keyboardHandler.setClipboard(configText);
            else if(key==GLFW.GLFW_KEY_BACKSPACE){if(replaceConfig)configText="";else if(!configText.isEmpty())configText=configText.substring(0,configText.offsetByCodePoints(configText.length(),-1));replaceConfig=false;}
            return true;
        }
        if(importOpen){if(key==GLFW.GLFW_KEY_ESCAPE){cancelImport();return true;}if(importBusy)return true;if(key==GLFW.GLFW_KEY_ENTER){importSound();return true;}if(key==GLFW.GLFW_KEY_A&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)replaceImport=true;else if(key==GLFW.GLFW_KEY_V&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0){importPath=(replaceImport?"":importPath)+minecraft.keyboardHandler.getClipboard();replaceImport=false;}else if(key==GLFW.GLFW_KEY_BACKSPACE){if(replaceImport)importPath="";else if(!importPath.isEmpty())importPath=importPath.substring(0,importPath.offsetByCodePoints(importPath.length(),-1));replaceImport=false;}return true;}
        if(editingMacro!=null){
            if("macroDraft".equals(listening)){if(key==GLFW.GLFW_KEY_ESCAPE){listening=null;return true;}int code=key==GLFW.GLFW_KEY_DELETE?-1:key;if(settings.conflicts("macro:"+editingMacro.id(),code)){message="Клавиша уже назначена в FreeVisuals";return true;}macroKey=code;listening=null;suppressMacroChar=key>=GLFW.GLFW_KEY_SPACE&&key<=GLFW.GLFW_KEY_GRAVE_ACCENT;return true;}
            if(key==GLFW.GLFW_KEY_ESCAPE){hide("macro");return true;}if(key==GLFW.GLFW_KEY_ENTER){saveMacro();return true;}
            if(key==GLFW.GLFW_KEY_BACKSPACE){if(replaceMacro)macroText="";else if(!macroText.isEmpty())macroText=macroText.substring(0,macroText.offsetByCodePoints(macroText.length(),-1));replaceMacro=false;}
            else if(key==GLFW.GLFW_KEY_A&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)replaceMacro=true;
            else if(key==GLFW.GLFW_KEY_V&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0){String paste=minecraft.keyboardHandler.getClipboard();macroText=new ChatBind(editingMacro.id(),macroKey,(replaceMacro?"":macroText)+paste).message();replaceMacro=false;}
            return true;
        }
        if(editingColor!=null){if(key==GLFW.GLFW_KEY_ESCAPE||key==GLFW.GLFW_KEY_ENTER){hide("color");commit();}else if(key==GLFW.GLFW_KEY_A&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)replaceHex=true;else if(key==GLFW.GLFW_KEY_V&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0){String value=minecraft.keyboardHandler.getClipboard().strip().replace("#","");if(value.matches("[0-9A-Fa-f]{6}"))setColor(Integer.parseInt(value,16));}else if(key==GLFW.GLFW_KEY_BACKSPACE){colorHex=replaceHex?"":colorHex.isEmpty()?"":colorHex.substring(0,colorHex.length()-1);replaceHex=false;}return true;}
        if(saveModal){if(key==GLFW.GLFW_KEY_ESCAPE)hide("save");else if(key==GLFW.GLFW_KEY_ENTER)savePreset();else if(key==GLFW.GLFW_KEY_BACKSPACE){if(replaceName)name="";else if(!name.isEmpty())name=name.substring(0,name.length()-1);replaceName=false;}else if(key==GLFW.GLFW_KEY_A&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0)replaceName=true;return true;}
        if(listening!=null){if(key==GLFW.GLFW_KEY_ESCAPE){listening=null;return true;}if(key==GLFW.GLFW_KEY_DELETE&& !listening.equals("menu"))key=GLFW.GLFW_KEY_UNKNOWN;int code=key;if(settings.conflicts(listening,code)){message="Эта клавиша уже назначена в FreeVisuals";return true;}switch(listening){case"menu"->settings.menuKey=code;case"zoom"->settings.zoomKey=code;case"watermark"->settings.watermarkKey=code;case"freelook"->settings.freelookKey=code;case"freecam"->settings.freecamKey=code;case"pearl"->settings.pearlKey=code;}listening=null;FreeVisualsClient.syncKeys();commit();return true;}
        if(plainMenu()&&key==GLFW.GLFW_KEY_F&&(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0){searchFocused=true;searchSelected=true;return true;}
        if(plainMenu()&&searchFocused){
            boolean ctrl=(event.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0;
            if(key==GLFW.GLFW_KEY_ESCAPE){search("");searchFocused=false;searchSelected=false;return true;}
            if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_TAB){searchFocused=false;return true;}
            if(ctrl&&key==GLFW.GLFW_KEY_A)searchSelected=true;
            else if(ctrl&&key==GLFW.GLFW_KEY_C)minecraft.keyboardHandler.setClipboard(search);
            else if(ctrl&&key==GLFW.GLFW_KEY_X){minecraft.keyboardHandler.setClipboard(search);search("");searchSelected=false;}
            else if(ctrl&&key==GLFW.GLFW_KEY_V){search((searchSelected?"":search)+minecraft.keyboardHandler.getClipboard());searchSelected=false;}
            else if(key==GLFW.GLFW_KEY_BACKSPACE){search(searchSelected||ctrl?"":search.isEmpty()?"":search.substring(0,search.offsetByCodePoints(search.length(),-1)));searchSelected=false;}
            else if(key==GLFW.GLFW_KEY_DELETE){search("");searchSelected=false;}
            else if(key==settings.menuKey){onClose();}
            return true;
        }
        if(key==settings.menuKey||key==GLFW.GLFW_KEY_ESCAPE){onClose();return true;}return super.keyPressed(event);
    }
    @Override public boolean charTyped(CharacterEvent event){if(plainMenu()&&searchFocused){if(event.isAllowedChatCharacter()&&!FreeVisualsClient.down(GLFW.GLFW_KEY_LEFT_CONTROL)&&!FreeVisualsClient.down(GLFW.GLFW_KEY_RIGHT_CONTROL)){search((searchSelected?"":search)+event.codepointAsString());searchSelected=false;}return true;}if(configOpen){if(event.isAllowedChatCharacter()){if(replaceConfig){configText="";replaceConfig=false;}if(configText.length()<ConfigKey.MAX_LENGTH)configText+=event.codepointAsString();}return true;}if(importOpen){if(!importBusy&&event.isAllowedChatCharacter()){if(replaceImport){importPath="";replaceImport=false;}if(importPath.length()<2048)importPath+=event.codepointAsString();}return true;}if(editingMacro!=null){if(suppressMacroChar){suppressMacroChar=false;return true;}if(listening==null&&event.isAllowedChatCharacter()){if(replaceMacro){macroText="";replaceMacro=false;}if(macroText.codePointCount(0,macroText.length())<256)macroText+=event.codepointAsString();}return true;}if(editingColor!=null){String character=event.codepointAsString().toUpperCase(Locale.ROOT);if(character.matches("[0-9A-F]")){if(replaceHex){colorHex="";replaceHex=false;}if(colorHex.length()<6)colorHex+=character;if(colorHex.length()==6)setColor(Integer.parseInt(colorHex,16));}return true;}if(saveModal&&event.isAllowedChatCharacter()){if(replaceName){name="";replaceName=false;}if(name.codePointCount(0,name.length())<28)name+=event.codepointAsString();return true;}return super.charTyped(event);}
}
