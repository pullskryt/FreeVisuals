package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.*;

/** The same physical-pixel glass pass and input transform as the FreeVisuals menu. */
public abstract class VisualScreen extends Screen {
    protected final Screen parent;private String feature="";
    public final void bindFeature(String key){this.feature=key;}
    protected float ox,oy,scale=1,mx,my;
    protected static final float W=960,H=640;
    protected static final int TEXT=0xFFF3F5F8,MUTED=0xFFB5BCC8;
    private final List<Hit> hits=new ArrayList<>();
    protected final Map<String,Field> fields=new LinkedHashMap<>();
    private final List<Field> visibleFields=new ArrayList<>();
    private Field focus;private Hit drag;private int frames;
    public record Hit(String id,float x,float y,float w,float h,Runnable action,DoubleConsumer move,boolean enabled){boolean contains(float x,float y){return x>=this.x&&y>=this.y&&x<this.x+w&&y<this.y+h;}}
    public static final class Field {public String value;int cursor,anchor,start,max;float x,y,w,h;Field(String text,int max){this.value=text;this.max=max;cursor=anchor=text.length();}void replace(String text){int a=Math.min(cursor,anchor),b=Math.max(cursor,anchor);String clean=text.codePoints().filter(c->!Character.isISOControl(c)).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();clean=clean.substring(0,Math.min(clean.length(),Math.max(0,max-value.length()+b-a)));value=value.substring(0,a)+clean+value.substring(b);cursor=anchor=a+clean.length();}}
    protected VisualScreen(Screen parent,String title){super(Component.literal(title));this.parent=parent;}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
    @Override public void render(GuiGraphics g,int x,int y,float dt){if(minecraft.level==null)renderPanorama(g,dt);}
    protected int accent(){return 0xFF000000|FreeVisualsClient.CONFIG.accent();}
    protected void save(){FreeVisualsClient.safeSave();}
    protected Field fieldValue(String key,String initial,int max){return fields.computeIfAbsent(key,k->new Field(initial,max));}
    protected abstract void paint(GlassRenderer r);
    public final void drawNative(GlassRenderer r){
        scale=Math.min(1.6f,Math.min(minecraft.getWindow().getWidth()/(W+64),minecraft.getWindow().getHeight()/(H+64)));
        ox=(minecraft.getWindow().getWidth()/scale-W)/2;oy=(minecraft.getWindow().getHeight()/scale-H)/2;
        double[] px={0},py={0};GLFW.glfwGetCursorPos(minecraft.getWindow().handle(),px,py);mx=(float)(px[0]*minecraft.getWindow().getWidth()/minecraft.getWindow().getScreenWidth()/scale)-ox;my=(float)(py[0]*minecraft.getWindow().getHeight()/minecraft.getWindow().getScreenHeight()/scale)-oy;
        hits.clear();visibleFields.clear();r.begin(scale);r.capture((float)FreeVisualsClient.CONFIG.value("glassBlur"));r.window(ox,oy,W,H,26);r.solid(ox,oy,W,H,26,0x250A1018);r.line(ox+24,oy+82,ox+W-24,oy+82,1,0x22FFFFFF);
        WingLogo.draw(r,ox+43,oy+43,26,1,0,accent());r.heading(r.fit(title.getString(),feature.isBlank()?720:550,25),ox+72,oy+24,25,TEXT);text(r,"FREEVISUALS",72,55,10,MUTED);button(r,"back","Назад",824,24,110,38,this::onClose,true);
        if(!feature.isBlank())button(r,"featureBind","Бинд: "+GlassScreen.keyName(FreeVisualsClient.CONFIG.featureBinds.getOrDefault(feature,-1)),650,24,160,38,()->minecraft.setScreen(new FeatureBindScreen(this,feature)),true);
        paint(r);
        r.projection(scale);text(r,"Сохраняется автоматически · ПКМ по переключателю — отдельный бинд",28,610,11,MUTED);
        if(System.getProperty("freevisuals.test.capture")!=null&&++frames==90)NativeSmoke.captureAndStop(minecraft);
    }
    protected void text(GlassRenderer r,String value,float x,float y,float size,int color){r.text(value,ox+x,oy+y,size,color);}
    protected void box(GlassRenderer r,float x,float y,float w,float h){r.panel(ox+x,oy+y,w,h,18,0);}
    protected void heading(GlassRenderer r,String value,float x,float y){r.heading(value,ox+x,oy+y,19,TEXT);}
    protected void button(GlassRenderer r,String id,String label,float x,float y,float w,float h,Runnable action,boolean enabled){
        boolean hot=enabled&&mx>=x&&my>=y&&mx<x+w&&my<y+h;r.glass(ox+x,oy+y,w,h,Math.min(12,h/2),hot?.3f:0);if(hot)r.solid(ox+x,oy+y,w,h,12,0x14FFFFFF);r.centeredText(r.fit(label,w-24,13),ox+x,oy+y,w,h,13,enabled?TEXT:0xFF737B89);hits.add(new Hit(id,x,y,w,h,action,null,enabled));
    }
    protected void toggle(GlassRenderer r,String key,String label,String hint,float x,float y,float w){boolean on=FreeVisualsClient.CONFIG.enabled(key);toggle(r,key,label,hint,x,y,w,on,()->{FreeVisualsClient.CONFIG.toggle(key);save();dev.freevisuals.client.notifications.Notifications.module(label,FreeVisualsClient.CONFIG.enabled(key));});}
    protected void toggle(GlassRenderer r,String id,String label,String hint,float x,float y,float w,boolean on,Runnable action){box(r,x,y,w,67);text(r,r.fit(label,w-84,15),x+17,y+12,15,TEXT);text(r,r.fit(hint,w-84,11),x+17,y+38,11,MUTED);r.solid(ox+x+w-59,oy+y+23,40,22,11,on?accent():0x506A7483);r.solid(ox+x+w-56+(on?18:0),oy+y+26,16,16,8,0xFFF8FAFC);hits.add(new Hit(id,x,y,w,67,action,null,true));}
    protected void range(GlassRenderer r,String key,float x,float y,float w){var option=dev.freevisuals.client.config.Catalog.find(key);double value=FreeVisualsClient.CONFIG.value(key);text(r,option.title(),x,y,14,TEXT);String label=value==Math.rint(value)?String.valueOf((int)value):String.valueOf(value);text(r,label,x+w-r.textWidth(label,13),y,13,MUTED);float yy=y+37;double t=(value-option.min())/(option.max()-option.min());r.solid(ox+x,oy+yy,w,4,2,0x35FFFFFF);r.solid(ox+x,oy+yy,(float)(w*t),4,2,accent());r.solid(ox+x+(float)(w*t)-6,oy+yy-4,12,12,6,TEXT);DoubleConsumer set=px->{double n=Math.clamp((px-x)/w,0,1);FreeVisualsClient.CONFIG.set(key,option.min()+n*(option.max()-option.min()));save();};hits.add(new Hit(key,x,y+22,w,30,()->{},set,true));}
    protected void field(GlassRenderer r,String id,String label,float x,float y,float w){Field f=fields.get(id);visibleFields.add(f);f.x=x;f.y=y+25;f.w=w;f.h=44;text(r,label,x,y,12,MUTED);r.glass(ox+x,oy+f.y,w,44,11,focus==f?.3f:0);if(focus==f)r.solid(ox+x,oy+f.y,w,44,11,0x99000000|(accent()&0xFFFFFF),1);float size=14;f.start=Math.min(f.start,f.cursor);while(f.start<f.cursor&&r.textWidth(f.value.substring(f.start,f.cursor),size)>w-30)f.start=f.value.offsetByCodePoints(f.start,1);if(f.cursor==0)f.start=0;
        r.scissor(ox+x+10,oy+f.y+3,w-20,38);int a=Math.max(f.start,Math.min(f.cursor,f.anchor)),b=Math.max(f.start,Math.max(f.cursor,f.anchor));if(focus==f&&b>a)r.solid(ox+x+12+r.textWidth(f.value.substring(f.start,a),size),oy+f.y+10,r.textWidth(f.value.substring(a,b),size),24,3,0x408EA5BD);text(r,f.value.substring(f.start),x+12,f.y+13,size,TEXT);if(focus==f&&(System.nanoTime()/500_000_000L)%2==0)r.solid(ox+x+12+r.textWidth(f.value.substring(f.start,f.cursor),size),oy+f.y+10,1,24,0,TEXT);r.endScissor();hits.add(new Hit(id,x,f.y,w,44,()->{focus=f;float target=mx-f.x-12;int index=f.start;while(index<f.value.length()){int next=f.value.offsetByCodePoints(index,1);if(r.textWidth(f.value.substring(f.start,next),14)>target)break;index=next;}f.cursor=f.anchor=index;},null,true));
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubled){if(event.button()==1){float x=(float)event.x()*minecraft.getWindow().getWidth()/width/scale-ox,y=(float)event.y()*minecraft.getWindow().getHeight()/height/scale-oy;var definitions=dev.freevisuals.client.input.FeatureBindings.definitions();for(var h:hits)if(h.enabled&&h.contains(x,y)&&definitions.containsKey(h.id)){minecraft.setScreen(new FeatureBindScreen(this,h.id));return true;}return false;}if(event.button()!=0)return false;float x=(float)event.x()*minecraft.getWindow().getWidth()/width/scale-ox,y=(float)event.y()*minecraft.getWindow().getHeight()/height/scale-oy;mx=x;my=y;for(int i=hits.size()-1;i>=0;i--){Hit hit=hits.get(i);if(hit.enabled&&hit.contains(x,y)){UiSounds.click();if(!fields.containsKey(hit.id))focus=null;hit.action.run();if(hit.move!=null){drag=hit;hit.move.accept(x);}return true;}}focus=null;return true;}
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){if(drag==null)return false;drag.move.accept(event.x()*minecraft.getWindow().getWidth()/width/scale-ox);return true;}
    @Override public boolean mouseReleased(MouseButtonEvent event){drag=null;return true;}
    @Override public boolean charTyped(CharacterEvent event){if(focus!=null&&event.isAllowedChatCharacter()){focus.replace(event.codepointAsString());return true;}return super.charTyped(event);}
    @Override public boolean keyPressed(KeyEvent e){int key=e.key();boolean ctrl=(e.modifiers()&GLFW.GLFW_MOD_CONTROL)!=0,shift=(e.modifiers()&GLFW.GLFW_MOD_SHIFT)!=0;if(key==GLFW.GLFW_KEY_ESCAPE){if(focus!=null){focus=null;return true;}onClose();return true;}if(focus==null)return super.keyPressed(e);Field f=focus;int lo=Math.min(f.cursor,f.anchor),hi=Math.max(f.cursor,f.anchor);if(ctrl&&key==GLFW.GLFW_KEY_A){f.anchor=0;f.cursor=f.value.length();}else if(ctrl&&key==GLFW.GLFW_KEY_V)f.replace(minecraft.keyboardHandler.getClipboard());else if(ctrl&&(key==GLFW.GLFW_KEY_C||key==GLFW.GLFW_KEY_X)){minecraft.keyboardHandler.setClipboard(f.value.substring(lo,hi));if(key==GLFW.GLFW_KEY_X)f.replace("");}else if(key==GLFW.GLFW_KEY_BACKSPACE){if(lo==hi&&lo>0)f.anchor=f.value.offsetByCodePoints(lo,-1);f.replace("");}else if(key==GLFW.GLFW_KEY_DELETE){if(lo==hi&&hi<f.value.length())f.anchor=f.value.offsetByCodePoints(hi,1);f.replace("");}else if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_RIGHT||key==GLFW.GLFW_KEY_HOME||key==GLFW.GLFW_KEY_END){f.cursor=key==GLFW.GLFW_KEY_HOME?0:key==GLFW.GLFW_KEY_END?f.value.length():key==GLFW.GLFW_KEY_LEFT?Math.max(0,f.cursor==0?0:f.value.offsetByCodePoints(f.cursor,-1)):Math.min(f.value.length(),f.cursor==f.value.length()?f.cursor:f.value.offsetByCodePoints(f.cursor,1));if(!shift)f.anchor=f.cursor;}else if(key==GLFW.GLFW_KEY_TAB){var all=new ArrayList<>(visibleFields);focus=all.get((all.indexOf(f)+1)%all.size());}return true;}
    protected void slider(String id,float x,float y,float w,float h,DoubleConsumer move){hits.add(new Hit(id,x,y,w,h,()->{},move,true));}
    protected void hit(String id,float x,float y,float w,float h,Runnable action,boolean enabled){hits.add(new Hit(id,x,y,w,h,action,null,enabled));}
    protected void blockInput(){hits.clear();}
    public List<Hit> controls(){return List.copyOf(hits);}
    @Override public void onClose(){save();ClosingWindows.request(this,parent,ox*scale,oy*scale,W*scale,H*scale);}
}
