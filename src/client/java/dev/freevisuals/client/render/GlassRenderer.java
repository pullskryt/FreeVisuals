package dev.freevisuals.client.render;

import com.mojang.blaze3d.opengl.GlTexture;
import dev.freevisuals.client.FreeVisualsClient;
import net.minecraft.client.Minecraft;
import org.lwjgl.BufferUtils;
import java.io.InputStream;
import java.nio.*;
import java.util.*;
import static org.lwjgl.opengl.GL33.*;

/** A native framebuffer renderer. Glass samples the world, never a solid panel fill. */
public final class GlassRenderer {
    private int solid,glass,blur,font,post,image,skinHead,backdrop,coverTexture,vao,scene,blurA,blurB,history,framebuffer,mainFramebuffer;
    private GlassRenderer backdropSource;
    private String coverId="";
    private boolean accentFont;
    private final Map<String,Integer> itemTextures=new HashMap<>();
    private int itemGeneration=-1;
    private int width,height;
    private float guiW,guiH,alpha=1,renderScale=1;
    private final LinkedHashMap<Integer,FontAtlas> fonts=new LinkedHashMap<>(16,.75f,true);
    private final Map<String,Integer> uniforms=new HashMap<>();
    private boolean historyReady;
    private float oldYaw,oldPitch;
    private double oldX,oldZ;
    public boolean initialized;

    public void initialize(){
        if(initialized)return;
        vao=glGenVertexArrays();framebuffer=glGenFramebuffers();mainFramebuffer=glGenFramebuffers();
        solid=program("solid");glass=program("glass");blur=program("blur");font=program("font");post=program("post");image=program("image");skinHead=program("skin_head");backdrop=program("backdrop");
        scene=texture();blurA=texture();blurB=texture();history=texture();initialized=true;
    }
    public void begin(float scale){
        glActiveTexture(GL_TEXTURE0);initialize();var target=Minecraft.getInstance().getMainRenderTarget();
        if(!(target.getColorTexture() instanceof GlTexture color))throw new IllegalStateException("FreeVisuals requires the OpenGL renderer");
        beginTarget(color.glId(),target.width,target.height,scale);
    }
    public void beginTarget(int colorTexture,int targetWidth,int targetHeight,float scale){
        glActiveTexture(GL_TEXTURE0);initialize();
        if(width!=targetWidth||height!=targetHeight){width=targetWidth;height=targetHeight;allocate(scene,width,height);allocate(history,width,height);allocate(blurA,Math.max(1,width/2),Math.max(1,height/2));allocate(blurB,Math.max(1,width/2),Math.max(1,height/2));historyReady=false;}
        glBindFramebuffer(GL_FRAMEBUFFER,mainFramebuffer);glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,colorTexture,0);glDrawBuffer(GL_COLOR_ATTACHMENT0);glReadBuffer(GL_COLOR_ATTACHMENT0);
        glViewport(0,0,width,height);glBindVertexArray(vao);glDisable(GL_DEPTH_TEST);glDepthMask(false);glDisable(GL_CULL_FACE);glDisable(GL_SCISSOR_TEST);glDisable(GL_FRAMEBUFFER_SRGB);glEnable(GL_BLEND);glBlendEquationSeparate(GL_FUNC_ADD,GL_FUNC_ADD);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);glColorMask(true,true,true,true);
        for(int i=0;i<3;i++)glBindSampler(i,0);
        projection(scale);alpha=1;backdropSource=null;
    }
    public void projection(float scale){renderScale=scale;guiW=width/scale;guiH=height/scale;}
    GlassRenderer actualBackdrop(){return backdropSource==null?this:backdropSource;}
    boolean useBackdrop(GlassRenderer source){if(source.width!=width||source.height!=height)return false;backdropSource=source;return true;}
    public void capture(float radius){
        backdropSource=null;
        if(FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.integer("uiStyle")==1)return;
        if(GuiStyles.reuseBackdrop(this))return;
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,scene);glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,width,height);
        int bw=Math.max(1,width/2),bh=Math.max(1,height/2);
        glDisable(GL_BLEND);glBindFramebuffer(GL_FRAMEBUFFER,framebuffer);glViewport(0,0,bw,bh);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,blurA,0);use(blur);bind(scene,0,"Scene",blur);u1(blur,"Sigma",Math.max(.75f,radius*.5f));u2(blur,"Direction",2f/width,0);full(blur,bw,bh);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,blurB,0);bind(blurA,0,"Scene",blur);u2(blur,"Direction",0,1f/bh);full(blur,bw,bh);
        glBindFramebuffer(GL_FRAMEBUFFER,mainFramebuffer);glViewport(0,0,width,height);glEnable(GL_BLEND);
    }
    public void postProcess(){
        var client=Minecraft.getInstance();var config=FreeVisualsClient.CONFIG;if(client.player==null){historyReady=false;return;}
        float yaw=client.player.getYRot(),pitch=client.player.getXRot();double x=client.player.getX(),z=client.player.getZ();
        float velocity=Math.min(1,(Math.abs(wrap(yaw-oldYaw))+Math.abs(pitch-oldPitch))*.065f+(float)Math.hypot(x-oldX,z-oldZ)*.5f);
        oldYaw=yaw;oldPitch=pitch;oldX=x;oldZ=z;
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,scene);glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,width,height);
        float mix=historyReady&&config.enabled("motionBlurEnabled")?(float)config.value("motionBlur")/100*velocity*.78f:0;
        glDisable(GL_BLEND);use(post);bind(scene,0,"Scene",post);bind(history,1,"History",post);u1(post,"HistoryMix",mix);u1(post,"Saturation",dev.freevisuals.client.effects.KillOverlay.active()?0:config.enabled("colorCorrection")?(float)config.value("saturation")/100:1);full(post,width,height);glEnable(GL_BLEND);
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,history);glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,width,height);historyReady=true;
    }
    private static float wrap(float n){return (n+540)%360-180;}
    public void opacity(float alpha){this.alpha=Math.max(0,Math.min(1,alpha));}
    public void backdrop(float seconds){use(backdrop);rect(backdrop,0,0,guiW,guiH);u1(backdrop,"Time",seconds%10000);u2(backdrop,"Resolution",width,height);int accent=FreeVisualsClient.CONFIG==null?0xBD86FF:FreeVisualsClient.CONFIG.accent();glUniform3f(loc(backdrop,"Accent"),((accent>>16)&255)/255f,((accent>>8)&255)/255f,(accent&255)/255f);glDrawArrays(GL_TRIANGLES,0,6);}
    public float opacity(){return alpha;}
    public org.joml.Matrix4f guiMatrix(){return new org.joml.Matrix4f().ortho(0,guiW,guiH,0,-1,1);}
    public float pixelUnit(){return 1/renderScale;}
    public void window(float x,float y,float w,float h,float radius){if(oldStyle())oldSurface(x,y,w,h,radius,0,0);else glass(x,y,w,h,radius,0);}
    public void panel(float x,float y,float w,float h,float radius,float emphasis){if(oldStyle())oldSurface(x,y,w,h,radius,emphasis,1);else glass(x,y,w,h,radius,emphasis);}
    private static boolean oldStyle(){return FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.integer("uiStyle")==1;}
    private void oldSurface(float x,float y,float w,float h,float radius,float emphasis,int level){
        int base=level==0?0x08080A:level==1?0x141417:0x242429;float blend=Math.clamp(emphasis*.16f,0,.16f);int color=0xFF000000,accent=FreeVisualsClient.CONFIG.accent();
        for(int shift:new int[]{16,8,0})color|=(int)(((base>>shift)&255)*(1-blend)+((accent>>shift)&255)*blend)<<shift;
        if(level==0)for(int i=5;i>=1;i--)solid(x-i,y+i*.5f,w+i*2,h+i,Math.min(27,radius)+i,0x08000000);
        solid(x,y,w,h,level==0?Math.min(27,radius):radius,color);solid(x,y,w,h,level==0?Math.min(27,radius):radius,level==0?0x28FFFFFF:level==1?0x13FFFFFF:0x1AFFFFFF,.7f);
    }
    public void glass(float x,float y,float w,float h,float radius,float emphasis){
        glass(x,y,w,h,radius,emphasis,(float)FreeVisualsClient.CONFIG.value("refraction")/100,FreeVisualsClient.CONFIG.accent());
    }
    public void glass(float x,float y,float w,float h,float radius,float emphasis,float refraction,int accent){
        if(oldStyle()){oldSurface(x,y,w,h,radius,emphasis,w>230&&h>60?1:2);return;}
        use(glass);rect(glass,x,y,w,h);u2(glass,"Resolution",width,height);u1(glass,"Radius",radius);u1(glass,"Opacity",alpha);u1(glass,"Refraction",refraction);u1(glass,"Emphasis",emphasis);glUniform3f(loc(glass,"Accent"),((accent>>16)&255)/255f,((accent>>8)&255)/255f,(accent&255)/255f);bind(backdropSource==null?scene:backdropSource.scene,0,"Scene",glass);bind(backdropSource==null?blurB:backdropSource.blurB,1,"Blurred",glass);glDrawArrays(GL_TRIANGLES,0,6);
    }
    public void solid(float x,float y,float w,float h,float radius,int argb){solid(x,y,w,h,radius,argb,0);}
    public void solid(float x,float y,float w,float h,float radius,int argb,float border){
        if(w<=0||h<=0)return;use(solid);rect(solid,x,y,w,h);u1(solid,"Radius",radius);u1(solid,"Border",border);color(solid,argb);glDrawArrays(GL_TRIANGLES,0,6);
    }
    public void line(float x,float y,float x2,float y2,float thickness,int color){
        float dx=x2-x,dy=y2-y,len=(float)Math.hypot(dx,dy);if(len<.01f)return;use(solid);rect(solid,(x+x2-len)/2,(y+y2-thickness)/2,len,thickness);u1(solid,"Rotation",(float)Math.atan2(dy,dx));u1(solid,"Radius",thickness/2);u1(solid,"Border",0);color(solid,color);glDrawArrays(GL_TRIANGLES,0,6);
    }
    public void text(String text,float x,float y,float size,int color){text(text,x,y,size,color,false);}
    public void heading(String text,float x,float y,float size,int color){
        accentFont=FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.integer("uiStyle")==1;
        try{text(text,x,y,size,color,!accentFont);}finally{accentFont=false;}
    }
    public float headingWidth(String text,float size){accentFont=FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.integer("uiStyle")==1;try{return textWidth(text,size);}finally{accentFont=false;}}
    public void cover(dev.freevisuals.client.media.MusicService.Cover cover,float x,float y,float size,float radius){coverRect(cover,x,y,size,size,radius);}
    public void coverRect(dev.freevisuals.client.media.MusicService.Cover cover,float x,float y,float w,float h,float radius){
        if(cover==null)return;
        if(!cover.id().equals(coverId)){
            if(coverTexture!=0)glDeleteTextures(coverTexture);
            glActiveTexture(GL_TEXTURE0);coverTexture=texture();
            ByteBuffer pixels=BufferUtils.createByteBuffer(cover.width()*cover.height()*4);
            for(int c:cover.argb())pixels.put((byte)(c>>16)).put((byte)(c>>8)).put((byte)c).put((byte)(c>>>24));pixels.flip();
            glPixelStorei(GL_UNPACK_ALIGNMENT,1);glPixelStorei(GL_UNPACK_ROW_LENGTH,0);glPixelStorei(GL_UNPACK_SKIP_ROWS,0);glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,cover.width(),cover.height(),0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);coverId=cover.id();
        }
        use(image);rect(image,x,y,w,h);u1(image,"Radius",radius);u1(image,"Opacity",alpha);bind(coverTexture,0,"Image",image);glDrawArrays(GL_TRIANGLES,0,6);
    }
    public void itemIcon(dev.freevisuals.client.media.MusicService.Cover icon,float x,float y,float size){
        if(icon==null)return;
        if(itemGeneration!=ItemIcons.generation()){for(int texture:itemTextures.values())glDeleteTextures(texture);itemTextures.clear();itemGeneration=ItemIcons.generation();}
        Integer tex=itemTextures.get(icon.id());if(tex==null){
            glActiveTexture(GL_TEXTURE0);tex=texture();glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
            ByteBuffer pixels=BufferUtils.createByteBuffer(icon.width()*icon.height()*4);for(int c:icon.argb())pixels.put((byte)(c>>16)).put((byte)(c>>8)).put((byte)c).put((byte)(c>>>24));pixels.flip();
            glPixelStorei(GL_UNPACK_ALIGNMENT,1);glPixelStorei(GL_UNPACK_ROW_LENGTH,0);glPixelStorei(GL_UNPACK_SKIP_ROWS,0);glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,icon.width(),icon.height(),0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);itemTextures.put(icon.id(),tex);
        }
        imageTexture(tex,x,y,size,size,0);
    }
    public void skinHead(int texture,float x,float y,float size,float radius){use(skinHead);rect(skinHead,x,y,size,size);u1(skinHead,"Radius",radius);u1(skinHead,"Opacity",alpha);bind(texture,0,"Image",skinHead);glDrawArrays(GL_TRIANGLES,0,6);}
    public void imageTexture(int texture,float x,float y,float w,float h,float radius){use(image);rect(image,x,y,w,h);u1(image,"Radius",radius);u1(image,"Opacity",alpha);bind(texture,0,"Image",image);glDrawArrays(GL_TRIANGLES,0,6);}
    public void text(String text,float x,float y,float size,int color,boolean glow){
        if(text==null||text.isEmpty())return;text=dev.freevisuals.client.StreamerMode.replaceNickname(text);FontAtlas page=fontPage(size);float pen=x*renderScale,baseline=Math.round(y*renderScale+page.ascent);
        use(font);u1(font,"Glow",glow&&FreeVisualsClient.CONFIG!=null?(float)FreeVisualsClient.CONFIG.value("glow")/100:0);color(font,color);
        for(int i=0;i<text.length();){int code=text.codePointAt(i);i+=Character.charCount(code);var glyph=page.glyph(code);bind(glyph.texture(),0,"Atlas",font);
            rect(font,Math.round(pen+glyph.bearingX())/renderScale,(baseline+glyph.bearingY())/renderScale,glyph.w()/renderScale,glyph.h()/renderScale);
            glUniform4f(loc(font,"UV"),glyph.x()/(float)FontAtlas.SIZE,glyph.y()/(float)FontAtlas.SIZE,(glyph.x()+glyph.w())/(float)FontAtlas.SIZE,(glyph.y()+glyph.h())/(float)FontAtlas.SIZE);glDrawArrays(GL_TRIANGLES,0,6);pen+=glyph.advance();}
    }
    private FontAtlas fontPage(float size){int pixels=Math.max(8,Math.min(96,Math.round(size*renderScale))),key=pixels+(accentFont?1000:0);FontAtlas page=fonts.get(key);if(page==null){if(fonts.size()>=40){var iterator=fonts.entrySet().iterator();var oldest=iterator.next();oldest.getValue().close();iterator.remove();}page=new FontAtlas(pixels,accentFont);fonts.put(key,page);}return page;}
    public float textWidth(String text,float size){FontAtlas page=fontPage(size);float width=0;for(int i=0;i<text.length();){int code=text.codePointAt(i);i+=Character.charCount(code);width+=page.advance(code);}return width/renderScale;}
    public float lineHeight(float size){return fontPage(size).lineHeight/renderScale;}
    public float centeredTop(String text,float y,float h,float size){FontAtlas page=fontPage(size);var bounds=page.inkBounds(text);return(y*renderScale+(h*renderScale-bounds.height)/2-bounds.y-page.ascent)/renderScale;}
    public void centeredText(String text,float x,float y,float w,float h,float size,int color){var bounds=fontPage(size).inkBounds(text);text(text,x+w/2-(bounds.x+bounds.width/2f)/renderScale,centeredTop(text,y,h,size),size,color);}
    public String fit(String text,float width,float size){if(textWidth(text,size)<=width)return text;String ellipsis="…";float remaining=width-textWidth(ellipsis,size);if(remaining<=0)return "";FontAtlas page=fontPage(size);int i=0;float used=0;while(i<text.length()){int code=text.codePointAt(i);float advance=page.advance(code)/renderScale;if(used+advance>remaining)break;used+=advance;i+=Character.charCount(code);}return text.substring(0,i)+ellipsis;}
    public void scissor(float x,float y,float w,float h){glEnable(GL_SCISSOR_TEST);float sx=width/guiW,sy=height/guiH;glScissor(Math.max(0,(int)(x*sx)),Math.max(0,(int)(height-(y+h)*sy)),Math.max(0,(int)(w*sx)),Math.max(0,(int)(h*sy)));}
    public void endScissor(){glDisable(GL_SCISSOR_TEST);}
    private void rect(int p,float x,float y,float w,float h){glUniform4f(loc(p,"Rect"),x,y,w,h);u2(p,"GuiSize",guiW,guiH);u1(p,"Rotation",0);}
    private void full(int p,float w,float h){glUniform4f(loc(p,"Rect"),0,0,w,h);u2(p,"GuiSize",w,h);u1(p,"Rotation",0);glDrawArrays(GL_TRIANGLES,0,6);}
    private void color(int p,int c){glUniform4f(loc(p,"Color"),((c>>16)&255)/255f,((c>>8)&255)/255f,(c&255)/255f,((c>>>24)&255)/255f*alpha);}
    private int loc(int p,String s){return uniforms.computeIfAbsent(p+":"+s,k->glGetUniformLocation(p,s));}
    private void u1(int p,String n,float v){glUniform1f(loc(p,n),v);}
    private void u2(int p,String n,float a,float b){glUniform2f(loc(p,n),a,b);}
    private void use(int p){glUseProgram(p);}
    private void bind(int texture,int unit,String name,int program){glActiveTexture(GL_TEXTURE0+unit);glBindTexture(GL_TEXTURE_2D,texture);glUniform1i(loc(program,name),unit);}
    private static int texture(){int t=glGenTextures();glBindTexture(GL_TEXTURE_2D,t);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);return t;}
    private static void allocate(int t,int w,int h){glBindTexture(GL_TEXTURE_2D,t);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,(ByteBuffer)null);}
    private int program(String name){int v=shader(GL_VERTEX_SHADER,read("quad.vert")),f=shader(GL_FRAGMENT_SHADER,read(name+".frag")),p=glCreateProgram();glAttachShader(p,v);glAttachShader(p,f);glBindFragDataLocation(p,0,"FragColor");glLinkProgram(p);glDeleteShader(v);glDeleteShader(f);if(glGetProgrami(p,GL_LINK_STATUS)==0)throw new IllegalStateException(name+": "+glGetProgramInfoLog(p));return p;}
    private static int shader(int kind,String source){int s=glCreateShader(kind);glShaderSource(s,source);glCompileShader(s);if(glGetShaderi(s,GL_COMPILE_STATUS)==0)throw new IllegalStateException(glGetShaderInfoLog(s));return s;}
    private static String read(String name){try(InputStream in=GlassRenderer.class.getResourceAsStream("/assets/freevisuals/shaders/"+name)){if(in==null)throw new IllegalStateException(name);return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}catch(Exception e){throw new IllegalStateException("Shader resource: "+name,e);}}

    /** Raw GL calls are isolated from Minecraft's cached render state. */
    public static final class State implements AutoCloseable {
        private final int program=glGetInteger(GL_CURRENT_PROGRAM),vao=glGetInteger(GL_VERTEX_ARRAY_BINDING),arrayBuffer=glGetInteger(GL_ARRAY_BUFFER_BINDING),depthFunction=glGetInteger(GL_DEPTH_FUNC),active=glGetInteger(GL_ACTIVE_TEXTURE),draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING),unpack=glGetInteger(GL_UNPACK_ALIGNMENT),rowLength=glGetInteger(GL_UNPACK_ROW_LENGTH),skipRows=glGetInteger(GL_UNPACK_SKIP_ROWS),skipPixels=glGetInteger(GL_UNPACK_SKIP_PIXELS);
        private final boolean blend=glIsEnabled(GL_BLEND),depth=glIsEnabled(GL_DEPTH_TEST),cull=glIsEnabled(GL_CULL_FACE),scissor=glIsEnabled(GL_SCISSOR_TEST),srgb=glIsEnabled(GL_FRAMEBUFFER_SRGB),depthMask=glGetBoolean(GL_DEPTH_WRITEMASK);
        private final int src=glGetInteger(GL_BLEND_SRC_RGB),dst=glGetInteger(GL_BLEND_DST_RGB),srcA=glGetInteger(GL_BLEND_SRC_ALPHA),dstA=glGetInteger(GL_BLEND_DST_ALPHA),eq=glGetInteger(GL_BLEND_EQUATION_RGB),eqA=glGetInteger(GL_BLEND_EQUATION_ALPHA);
        private final int[] viewport=new int[4],box=new int[4],textures=new int[3],samplers=new int[3];
        private final ByteBuffer mask=BufferUtils.createByteBuffer(4);
        public State(){glGetIntegerv(GL_VIEWPORT,viewport);glGetIntegerv(GL_SCISSOR_BOX,box);glGetBooleanv(GL_COLOR_WRITEMASK,mask);for(int i=0;i<3;i++){glActiveTexture(GL_TEXTURE0+i);textures[i]=glGetInteger(GL_TEXTURE_BINDING_2D);samplers[i]=glGetInteger(GL_SAMPLER_BINDING);}glActiveTexture(active);}
        public void close(){glUseProgram(program);glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,arrayBuffer);glDepthFunc(depthFunction);for(int i=0;i<3;i++){glActiveTexture(GL_TEXTURE0+i);glBindTexture(GL_TEXTURE_2D,textures[i]);glBindSampler(i,samplers[i]);}glActiveTexture(active);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);glBindFramebuffer(GL_READ_FRAMEBUFFER,read);glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);glScissor(box[0],box[1],box[2],box[3]);enabled(GL_BLEND,blend);enabled(GL_DEPTH_TEST,depth);enabled(GL_CULL_FACE,cull);enabled(GL_SCISSOR_TEST,scissor);enabled(GL_FRAMEBUFFER_SRGB,srgb);glDepthMask(depthMask);glColorMask(mask.get(0)!=0,mask.get(1)!=0,mask.get(2)!=0,mask.get(3)!=0);glBlendFuncSeparate(src,dst,srcA,dstA);glBlendEquationSeparate(eq,eqA);glPixelStorei(GL_UNPACK_ALIGNMENT,unpack);glPixelStorei(GL_UNPACK_ROW_LENGTH,rowLength);glPixelStorei(GL_UNPACK_SKIP_ROWS,skipRows);glPixelStorei(GL_UNPACK_SKIP_PIXELS,skipPixels);}
        private static void enabled(int state,boolean enabled){if(enabled)glEnable(state);else glDisable(state);}
    }
}
