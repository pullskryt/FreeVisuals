package dev.freevisuals.client.render;

import com.mojang.blaze3d.opengl.GlTexture;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import java.util.*;
import java.util.function.Consumer;
import static org.lwjgl.opengl.GL33.*;

/** Native glass is composited as normal GUI textures, before the real vanilla item renderer. */
public final class GuiStyles {
    private record Layer(Identifier id,DynamicTexture texture,int width,int height){}
    private static final Map<String,Layer> layers=new HashMap<>();
    private static final Map<Object,Layer> menuRegions=new IdentityHashMap<>();
    private static Object menuOwner;
    private static final Map<Object,Layer> hudRegions=new HashMap<>();
    private static final GlassRenderer renderer=new GlassRenderer();
    private static int scratch,framebuffer,program,vao,sw,sh,imageLocation,regionLocation;
    private static long frame,captured=-1,hotbarFrame=-1;
    private static boolean failed;
    private static final Selector hotbar=new Selector(false),inventory=new Selector(true);
    private static Object inventoryOwner;
    public static void beginFrame(){frame++;}
    public static long frameId(){return frame;}
    static boolean reuseBackdrop(GlassRenderer target){if(target==renderer||captured!=frame)return false;return target.useBackdrop(renderer);}
    private static final class Selector {
        final boolean inventory;
        Selector(boolean inventory){this.inventory=inventory;}
        float x,y,alpha;long last;
        void update(float tx,float ty,boolean visible){long now=System.nanoTime();float dt=last==0?1:Math.min(1,(now-last)/1e9f);last=now;if(dt>.25f){x=tx;y=ty;alpha=visible?1:0;return;}if(visible&&alpha<.015f){x=tx;y=ty;}float rate=(float)FreeVisualsClient.CONFIG.value(inventory?"inventorySlotAnimation":"slotAnimation");if(FreeVisualsClient.CONFIG.enabled("animations")){x=Motion.approach(x,tx,rate,dt);y=Motion.approach(y,ty,rate,dt);alpha=Motion.approach(alpha,visible?1:0,22,dt);}else{x=tx;y=ty;alpha=visible?1:0;}}
        void draw(GlassRenderer r,float tx,float ty,float w,float h,boolean visible){float oldX=x,oldY=y,oldAlpha=alpha;long oldTime=last;update(tx,ty,visible);if(alpha<.01f)return;int rgb=FreeVisualsClient.CONFIG.accent();
            if(oldAlpha>.02f&&oldTime!=0&&last-oldTime<250_000_000L&&FreeVisualsClient.CONFIG.enabled(inventory?"inventorySlotMotionBlur":"slotMotionBlur")&&FreeVisualsClient.CONFIG.enabled("motionBlurEnabled")){
                float seconds=oldTime==0?.016f:Math.max(.002f,(last-oldTime)/1e9f),strength=(float)FreeVisualsClient.CONFIG.value("motionBlur")/100;float dx=Math.clamp((x-oldX)/seconds*.025f,-50,50)*strength,dy=Math.clamp((y-oldY)/seconds*.025f,-50,50)*strength;
                for(int i=6;i>=1;i--){float t=i/6f;r.solid(x-dx*t,y-dy*t,w,h,5,((int)(alpha*22*(1-t*.7))<<24)|rgb,1.3f);}
            }
            r.solid(x,y,w,h,5,((int)(alpha*34)<<24)|rgb);r.solid(x,y,w,h,5,((int)(alpha*225)<<24)|rgb,1.3f);
        }
    }
    public static boolean render(GuiGraphics graphics,String name,int offsetX,int offsetY,Consumer<GlassRenderer> drawing){
        if(failed||FreeVisualsClient.CONFIG==null)return false;var c=Minecraft.getInstance();var target=c.getMainRenderTarget();int width=target.width,height=target.height;float scale=width/(float)graphics.guiWidth();
        try(var saved=new GlassRenderer.State()){
            initialize(width,height);Layer layer=layers.get(name);
            if(layer==null||layer.width!=width||layer.height!=height){var texture=new DynamicTexture("FreeVisuals "+name,width,height,true);var id=Identifier.fromNamespaceAndPath("freevisuals","gui/"+name);c.getTextureManager().register(id,texture);layer=new Layer(id,texture,width,height);layers.put(name,layer);}
            renderer.begin(scale);if(captured!=frame){renderer.capture((float)FreeVisualsClient.CONFIG.value("glassBlur"));captured=frame;}
            renderer.beginTarget(scratch,width,height,scale);glClearBufferfv(GL_COLOR,0,new float[]{0,0,0,0});drawing.accept(renderer);
            // GUI textures use straight alpha. Resolve our composited target and flip its origin.
            int destination=((GlTexture)layer.texture.getTexture()).glId();resolveRegion(scratch,destination,width,height,0,0,width,height);
            graphics.blit(RenderPipelines.GUI_TEXTURED,layer.id,offsetX,offsetY,0,0,graphics.guiWidth(),graphics.guiHeight(),width,height,width,height);return true;
        }catch(Throwable e){failed=true;FreeVisualsClient.LOG.error("Visual inventory/hotbar disabled after rendering error",e);return false;}
    }

    /** Small output textures share the full-screen glass capture; widget input stays vanilla. */
    public static boolean menuRegion(GuiGraphics graphics,Object key,int x,int y,int w,int h,Consumer<GlassRenderer> drawing){return region(graphics,key,x,y,w,h,0,0,false,drawing);}
    public static boolean hudRegion(GuiGraphics graphics,String name,float x,float y,float w,float h,int offsetX,int offsetY,Consumer<GlassRenderer> drawing){return region(graphics,name,(int)Math.floor(x),(int)Math.floor(y),(int)Math.ceil(w+1),(int)Math.ceil(h+1),offsetX,offsetY,true,drawing);}
    private static boolean region(GuiGraphics graphics,Object key,int x,int y,int w,int h,int offsetX,int offsetY,boolean hud,Consumer<GlassRenderer> drawing){
        if(failed||FreeVisualsClient.CONFIG==null||w<1||h<1)return false;
        var c=Minecraft.getInstance();int width=c.getMainRenderTarget().width,height=c.getMainRenderTarget().height;float scale=width/(float)graphics.guiWidth();
        int px=Math.round(x*scale),py=Math.round(y*scale),pw=Math.max(1,Math.round(w*scale)),ph=Math.max(1,Math.round(h*scale));
        try(var saved=new GlassRenderer.State()){
            initialize(width,height);
            if(!hud&&menuOwner!=c.screen){for(var old:menuRegions.values())c.getTextureManager().release(old.id);menuRegions.clear();menuOwner=c.screen;}
            var regions=hud?hudRegions:menuRegions;
            Layer layer=regions.get(key);
            if(layer==null||layer.width!=pw||layer.height!=ph){var id=layer==null?Identifier.fromNamespaceAndPath("freevisuals",(hud?"hud/region_":"menu/widget_")+regions.size()):layer.id;var texture=new DynamicTexture("FreeVisuals menu widget",pw,ph,true);c.getTextureManager().register(id,texture);layer=new Layer(id,texture,pw,ph);regions.put(key,layer);}
            if(hud){renderer.begin(scale);if(captured!=frame){renderer.capture((float)FreeVisualsClient.CONFIG.value("glassBlur"));captured=frame;}}
            renderer.beginTarget(scratch,width,height,scale);glEnable(GL_SCISSOR_TEST);glScissor(px,height-py-ph,pw,ph);glClearBufferfv(GL_COLOR,0,new float[]{0,0,0,0});drawing.accept(renderer);glDisable(GL_SCISSOR_TEST);
            int destination=((GlTexture)layer.texture.getTexture()).glId();resolveRegion(scratch,destination,width,height,px,py,pw,ph);
            graphics.blit(RenderPipelines.GUI_TEXTURED,layer.id,x+offsetX,y+offsetY,0,0,w,h,pw,ph,pw,ph);return true;
        }catch(Throwable e){failed=true;FreeVisualsClient.LOG.error("Menu glass disabled after rendering error",e);return false;}
    }
    public static void hotbar(GuiGraphics graphics){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("visualHotbar")||c.player==null)return;
        int x=graphics.guiWidth()/2-91,y=graphics.guiHeight()-22,selected=c.player.getInventory().getSelectedSlot();
        if(hudRegion(graphics,"hotbar",x-37,y-6,260,34,0,0,r->{r.panel(x-2,y-2,186,26,9,0);for(int i=0;i<9;i++)r.solid(x+1+i*20,y+1,18,19,4,0x08FFFFFF);hotbar.draw(r,x-1+selected*20,y-1,23,23,true);
            if(!c.player.getOffhandItem().isEmpty()){boolean left=c.player.getMainArm().getOpposite()==net.minecraft.world.entity.HumanoidArm.LEFT;r.panel(left?x-29:x+182,y-1,29,24,8,0);}
        }))hotbarFrame=frame;
    }
    public static boolean replacedHotbar(){return hotbarFrame==frame;}
    public static boolean inventoryBackground(GuiGraphics graphics,int x,int y,int width,int height,java.util.List<Slot> slots){
        if(!enabledInventory())return false;
        return hudRegion(graphics,"inventory",x-5,y-5,width+10,height+10,0,0,r->{
            r.panel(x-3,y-3,width+6,height+6,12,0);
            for(Slot slot:slots)if(slot.isActive()){r.glass(x+slot.x-1,y+slot.y-1,18,18,4,0);r.solid(x+slot.x-1,y+slot.y-1,18,18,4,0x16FFFFFF,.6f);}
            if(FreeVisualsClient.CONFIG.enabled("inventoryWatermark"))Icons.wings(r,x+127,y+63,16,0xFF000000|FreeVisualsClient.CONFIG.accent());
        });
    }
    public static boolean enabledInventory(){return FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("visualInventory")&&Minecraft.getInstance().screen instanceof InventoryScreen;}
    public static boolean inventorySelection(GuiGraphics graphics,Slot slot,int left,int top){
        if(!enabledInventory())return false;var owner=Minecraft.getInstance().screen;if(inventoryOwner!=owner){inventoryOwner=owner;inventory.last=0;}
        boolean visible=slot!=null&&slot.isHighlightable();float x=visible?left+slot.x-2:inventory.x,y=visible?top+slot.y-2:inventory.y;
        return hudRegion(graphics,"inventory_selection",left-57,top-57,290,280,-left,-top,r->inventory.draw(r,x,y,20,20,visible));
    }
    public static int inventoryHudHeight(){return FreeVisualsClient.CONFIG.enabled("inventoryHudTitle")?84:68;}
    public static void miniInventory(GuiGraphics graphics){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;if(s==null||!s.enabled("miniInventory")||FreeVisualsClient.dialogHidesHud()||c.player==null||c.options.hideGui||c.screen instanceof dev.freevisuals.client.ui.GlassScreen)return;
        float scale=HudSystem.density()*(float)s.placement(HudElement.MINI_INVENTORY).scale(),guiScale=c.getWindow().getWidth()/(float)graphics.guiWidth(),w=184,h=inventoryHudHeight();scale=Math.min(scale,Math.min((c.getWindow().getWidth()-16)/w,(c.getWindow().getHeight()-16)/h));
        var rect=s.placement(HudElement.MINI_INVENTORY).resolve(c.getWindow().getWidth(),c.getWindow().getHeight(),w*scale,h*scale);float x=rect.x()/guiScale,y=rect.y()/guiScale,k=scale/guiScale;boolean title=s.enabled("inventoryHudTitle");
        try(var transition=HudTransitions.gui(HudElement.MINI_INVENTORY,x-3,y-3,w*k+6,h*k+6,c.screen instanceof dev.freevisuals.client.ui.HudEditorScreen)){
        hudRegion(graphics,"mini_inventory",x-3,y-3,w*k+6,h*k+6,0,0,r->{r.panel(x,y,w*k,h*k,12*k,0);if(title)r.text("INVENTORY",x+10*k,y+6*k,8*k,0xFF000000|s.accent());for(int row=0;row<3;row++)for(int col=0;col<9;col++)r.solid(x+(10+col*18)*k,y+((title?22:7)+row*18)*k,17*k,17*k,3*k,0x0DFFFFFF);});
        graphics.pose().pushMatrix();graphics.pose().translate(x,y);graphics.pose().scale(k,k);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++){var stack=c.player.getInventory().getItem(9+row*9+col);int xx=10+col*18,yy=(title?22:7)+row*18;graphics.renderItem(stack,xx,yy);graphics.renderItemDecorations(c.font,stack,xx,yy);}graphics.pose().popMatrix();
        }
    }
    /** Allocate only a cropped alpha layer when a native-GL HUD starts disappearing. */
    public static int captureHud(GlassRenderer source,float x,float y,float w,float h,Consumer<GlassRenderer> draw){
        var target=Minecraft.getInstance().getMainRenderTarget();int width=target.width,height=target.height;
        int px=(int)Math.floor(x),py=(int)Math.floor(y),pw=Math.max(1,(int)Math.ceil(w)),ph=Math.max(1,(int)Math.ceil(h));
        try(var saved=new GlassRenderer.State()){
            initialize(width,height);var backdrop=source.actualBackdrop();renderer.beginTarget(scratch,width,height,1);if(backdrop!=renderer)renderer.useBackdrop(backdrop);
            glEnable(GL_SCISSOR_TEST);glScissor(px,height-py-ph,pw,ph);glClearBufferfv(GL_COLOR,0,new float[]{0,0,0,0});draw.accept(renderer);glDisable(GL_SCISSOR_TEST);
            int texture=glGenTextures();glBindTexture(GL_TEXTURE_2D,texture);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,pw,ph,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
            resolveRegion(scratch,texture,width,height,px,py,pw,ph);return texture;
        }
    }
    /** Top-left GUI crop, straight-alpha output and vertical flip, shared by menus and HUD. */
    static void resolveRegion(int source,int destination,int width,int height,int px,int py,int pw,int ph){
        initialize(width,height);glBindFramebuffer(GL_FRAMEBUFFER,framebuffer);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,destination,0);glViewport(0,0,pw,ph);glDisable(GL_BLEND);glDisable(GL_DEPTH_TEST);glDisable(GL_SCISSOR_TEST);glUseProgram(program);glBindVertexArray(vao);glActiveTexture(GL_TEXTURE0);glBindSampler(0,0);glBindTexture(GL_TEXTURE_2D,source);glUniform1i(imageLocation,0);glUniform4f(regionLocation,px/(float)width,(height-py-ph)/(float)height,pw/(float)width,ph/(float)height);glDrawArrays(GL_TRIANGLES,0,6);
    }
    private static void initialize(int width,int height){
        if(scratch==0){scratch=glGenTextures();framebuffer=glGenFramebuffers();vao=glGenVertexArrays();int v=shader(GL_VERTEX_SHADER,"#version 150\nout vec2 UV;void main(){int i=gl_VertexID;vec2 p=vec2((i==1||i==4||i==5)?1.:0.,(i==2||i==3||i==5)?1.:0.);gl_Position=vec4(p*2.-1.,0,1);UV=vec2(p.x,1.-p.y);}");int f=shader(GL_FRAGMENT_SHADER,"#version 150\nuniform sampler2D Image;uniform vec4 Region;in vec2 UV;out vec4 FragColor;void main(){vec4 c=texture(Image,Region.xy+UV*Region.zw);FragColor=c.a>.001?vec4(c.rgb/c.a,c.a):vec4(0);}");program=glCreateProgram();glAttachShader(program,v);glAttachShader(program,f);glBindFragDataLocation(program,0,"FragColor");glLinkProgram(program);glDeleteShader(v);glDeleteShader(f);if(glGetProgrami(program,GL_LINK_STATUS)==0)throw new IllegalStateException(glGetProgramInfoLog(program));imageLocation=glGetUniformLocation(program,"Image");regionLocation=glGetUniformLocation(program,"Region");}
        if(sw!=width||sh!=height){sw=width;sh=height;glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,scratch);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);}
    }
    private static int shader(int kind,String source){int shader=glCreateShader(kind);glShaderSource(shader,source);glCompileShader(shader);if(glGetShaderi(shader,GL_COMPILE_STATUS)==0)throw new IllegalStateException(glGetShaderInfoLog(shader));return shader;}
    private GuiStyles(){}
}
