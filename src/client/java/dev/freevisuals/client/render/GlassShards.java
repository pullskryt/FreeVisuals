package dev.freevisuals.client.render;
import java.util.*;
import static org.lwjgl.opengl.GL33.*;
/** Snapshots only while closing. Restores the parent and breaks actual UI pixels into triangles. */
public final class GlassShards {
 private static final class Frame {int back,front,w,h;boolean copied,detached,layer;float opacity=1;float cropX,cropY,cropW,cropH;long touched;}
 private static final Map<String,Frame> frames=new HashMap<>();private static int program,vao;
 private static int texture(int w,int h){int id=glGenTextures();glBindTexture(GL_TEXTURE_2D,id);glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);return id;}
 private static void copy(int id,int w,int h){glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,id);glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,0,0,w,h);}
 private static void drop(Frame f){glDeleteTextures(f.back);glDeleteTextures(f.front);}
 public static void begin(String key,boolean closing){
  var old=frames.get(key);if(!closing){if(old!=null){drop(old);frames.remove(key);}return;}
  if(old==null){int[] vp=new int[4];glGetIntegerv(GL_VIEWPORT,vp);Frame f=new Frame();f.w=vp[2];f.h=vp[3];f.back=texture(f.w,f.h);f.front=texture(f.w,f.h);copy(f.back,f.w,f.h);frames.put(key,f);old=f;}old.touched=System.nanoTime();
 }
 public static void snapshot(String key,float x,float y,float width,float height){Frame old=frames.remove(key);if(old!=null)drop(old);int[] vp=new int[4];glGetIntegerv(GL_VIEWPORT,vp);Frame f=new Frame();f.w=vp[2];f.h=vp[3];f.front=texture(f.w,f.h);copy(f.front,f.w,f.h);f.detached=true;f.copied=true;f.cropX=x;f.cropY=y;f.cropW=width;f.cropH=height;f.touched=System.nanoTime();frames.put(key,f);}
 public static void layer(String key,int texture,int screenWidth,int screenHeight,float x,float y,float width,float height,float opacity){Frame old=frames.remove(key);if(old!=null)drop(old);Frame f=new Frame();f.front=texture;f.w=screenWidth;f.h=screenHeight;f.copied=true;f.detached=true;f.layer=true;f.opacity=opacity;f.cropX=x;f.cropY=y;f.cropW=width;f.cropH=height;f.touched=System.nanoTime();frames.put(key,f);}
 public static void prune(){long now=System.nanoTime();frames.values().removeIf(f->{if(now-f.touched<900_000_000L)return false;drop(f);return true;});}
 private static int shader(int type,String code){int s=glCreateShader(type);glShaderSource(s,code);glCompileShader(s);if(glGetShaderi(s,GL_COMPILE_STATUS)==0)throw new IllegalStateException(glGetShaderInfoLog(s));return s;}
 private static void init(){if(program!=0)return;
  int v=shader(GL_VERTEX_SHADER,"""
  #version 150
  uniform vec2 Resolution;uniform vec2 A;uniform vec2 B;uniform vec2 C;uniform vec2 Drift;uniform float Angle;uniform int Mode;out vec2 UV;
  void main(){int i=gl_VertexID;vec2 p;if(Mode==0){p=vec2((i==1||i==4||i==5)?1.:0.,(i==2||i==3||i==5)?1.:0.)*Resolution;}else{p=i==0?A:i==1?B:C;}UV=vec2(p.x/Resolution.x,1.-p.y/Resolution.y);vec2 center=(A+B+C)/3.;if(Mode==1){vec2 q=p-center;float c=cos(Angle),s=sin(Angle);p=center+mat2(c,s,-s,c)*q+Drift;}gl_Position=vec4(p.x/Resolution.x*2.-1.,1.-p.y/Resolution.y*2.,0,1);}
  """);int f=shader(GL_FRAGMENT_SHADER,"""
  #version 150
  uniform sampler2D Front;uniform sampler2D Back;uniform float Fade;uniform int Mode;uniform int Detached;uniform vec4 Crop;uniform vec2 Resolution;in vec2 UV;out vec4 FragColor;
  void main(){if(Mode==0){FragColor=texture(Back,UV);return;}vec4 c=texture(Front,UV);if(Detached==2){vec2 p=vec2(UV.x,1.-UV.y)*Resolution;vec2 local=(p-Crop.xy)/Crop.zw;if(any(lessThan(local,vec2(0)))||any(greaterThan(local,vec2(1))))discard;c=texture(Front,local);FragColor=vec4(c.rgb,c.a*Fade);return;}if(Detached==1){vec2 p=vec2(UV.x,1.-UV.y)*Resolution;float radius=min(18.,min(Crop.z,Crop.w)*.16);vec2 q=abs(p-Crop.xy-Crop.zw*.5)-(Crop.zw*.5-radius);float d=length(max(q,0.))+min(max(q.x,q.y),0.)-radius;if(d>0.)discard;}else if(length(c-texture(Back,UV))<.008)discard;FragColor=vec4(c.rgb,Fade);}
  """);program=glCreateProgram();glAttachShader(program,v);glAttachShader(program,f);glBindFragDataLocation(program,0,"FragColor");glLinkProgram(program);glDeleteShader(v);glDeleteShader(f);if(glGetProgrami(program,GL_LINK_STATUS)==0)throw new IllegalStateException(glGetProgramInfoLog(program));vao=glGenVertexArrays();}
 private static int loc(String name){return glGetUniformLocation(program,name);}
 public static void finish(String key,float x,float y,float w,float h,float progress){Frame f=frames.get(key);if(f==null)return;f.touched=System.nanoTime();try(var saved=new GlassRenderer.State()){
  if(!f.copied){copy(f.front,f.w,f.h);f.copied=true;}init();glUseProgram(program);glBindVertexArray(vao);glDisable(GL_DEPTH_TEST);glDisable(GL_SCISSOR_TEST);glDisable(GL_CULL_FACE);glActiveTexture(GL_TEXTURE0);glBindSampler(0,0);glBindTexture(GL_TEXTURE_2D,f.front);glUniform1i(loc("Front"),0);glActiveTexture(GL_TEXTURE1);glBindSampler(1,0);glBindTexture(GL_TEXTURE_2D,f.back);glUniform1i(loc("Back"),1);glUniform2f(loc("Resolution"),f.w,f.h);glUniform1i(loc("Detached"),f.layer?2:f.detached?1:0);glUniform4f(loc("Crop"),f.cropX,f.cropY,f.cropW,f.cropH);if(!f.detached){glUniform1i(loc("Mode"),0);glDisable(GL_BLEND);glDrawArrays(GL_TRIANGLES,0,6);}
  glUniform1i(loc("Mode"),1);glEnable(GL_BLEND);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);float t=Math.clamp(progress,0,1);glUniform1f(loc("Fade"),(f.layer?f.opacity:f.detached?.8f:1)*(1-t)*(1-t));
  for(int row=0;row<6;row++)for(int col=0;col<8;col++)for(int half=0;half<2;half++){float ax=x+col*w/8,ay=y+row*h/6,bx=ax+w/8,by=ay+h/6;float cx=half==0?bx:ax,cy=half==0?ay:by;glUniform2f(loc("A"),ax,ay);glUniform2f(loc("B"),bx,by);glUniform2f(loc("C"),cx,cy);float seed=(row*8+col)*2+half,side=(col-3.5f)/3.5f;glUniform2f(loc("Drift"),side*t*(55+seed%7*10),t*t*180-t*(35+seed%5*14));glUniform1f(loc("Angle"),side*t*(.25f+seed%4*.17f));glDrawArrays(GL_TRIANGLES,0,3);}
 }}
 private GlassShards(){}
}
