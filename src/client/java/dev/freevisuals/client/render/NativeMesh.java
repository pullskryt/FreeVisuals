package dev.freevisuals.client.render;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.lwjgl.BufferUtils;
import java.nio.FloatBuffer;
import java.util.Arrays;
import static org.lwjgl.opengl.GL33.*;

/** Small bounded meshes for cosmetic effects and the skin preview. */
public final class NativeMesh {
    private int program,vao,vbo,skinSampler,fontSampler;
    private FloatBuffer upload;
    private Builder uploaded;
    private long uploadedRevision=-1;
    public static final class Builder {
        private float[] data=new float[8192];private int used;private long revision;
        public void clear(){used=0;revision++;}
        public int vertices(){return used/9;}
        public float[] data(){return Arrays.copyOf(data,used);}
        private void vertex(Vector3f p,float u,float v,int color){
            if(used+9>9*65536)return;if(used+9>data.length)data=Arrays.copyOf(data,Math.min(9*65536,data.length*2));
            data[used++]=p.x;data[used++]=p.y;data[used++]=p.z;data[used++]=u;data[used++]=v;data[used++]=((color>>16)&255)/255f;data[used++]=((color>>8)&255)/255f;data[used++]=(color&255)/255f;data[used++]=((color>>>24)&255)/255f;
        }
        public void quad(Vector3f a,Vector3f b,Vector3f c,Vector3f d,int color){quad(a,b,c,d,0,0,1,1,color);}
        public void quad(Vector3f a,Vector3f b,Vector3f c,Vector3f d,float u,float v,float u2,float v2,int color){if(used+54>9*65532)return;revision++;vertex(a,u,v2,color);vertex(b,u2,v2,color);vertex(c,u2,v,color);vertex(a,u,v2,color);vertex(c,u2,v,color);vertex(d,u,v,color);}
        public void coloredQuad(Vector3f a,Vector3f b,Vector3f c,Vector3f d,int ca,int cb,int cc,int cd){if(used+54>9*65532)return;revision++;vertex(a,0,0,ca);vertex(b,0,0,cb);vertex(c,0,0,cc);vertex(a,0,0,ca);vertex(c,0,0,cc);vertex(d,0,0,cd);}
        public void triangle(Vector3f a,Vector3f b,Vector3f c,int ca,int cb,int cc){if(used+27>9*65532)return;revision++;vertex(a,0,0,ca);vertex(b,0,0,cb);vertex(c,0,0,cc);}
        public void line(Vector3f a,Vector3f b,float width,int color){Vector3f delta=new Vector3f(b).sub(a),side=new Vector3f(delta).cross(new Vector3f(a).add(b).mul(-.5f));if(side.lengthSquared()<1e-8)side.set(width,0,0);else side.normalize(width/2);quad(new Vector3f(a).sub(side),new Vector3f(b).sub(side),new Vector3f(b).add(side),new Vector3f(a).add(side),color);}
    }
    /** Release an owned preview mesh when its screen closes. World meshes remain reusable. */
    public void close(){if(program!=0)glDeleteProgram(program);if(vao!=0)glDeleteVertexArrays(vao);if(vbo!=0)glDeleteBuffers(vbo);if(skinSampler!=0)glDeleteSamplers(skinSampler);if(fontSampler!=0)glDeleteSamplers(fontSampler);program=vao=vbo=skinSampler=fontSampler=0;upload=null;uploaded=null;uploadedRevision=-1;}
    public void draw(Builder builder,Matrix4fc matrix,int texture){
        draw(builder,matrix,texture,1);
    }
    public void draw(Builder builder,Matrix4fc matrix,int texture,float opacity){
        draw(builder,matrix,texture,opacity,texture==0?0:1,0);
    }
    public void drawText(Builder builder,Matrix4fc matrix,int texture,float opacity,float glow){draw(builder,matrix,texture,opacity,2,glow);}
    private void draw(Builder builder,Matrix4fc matrix,int texture,float opacity,int mode,float glow){
        if(builder.vertices()==0)return;initialize();glUseProgram(program);glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);
        if(uploaded!=builder||uploadedRevision!=builder.revision){if(upload==null)upload=BufferUtils.createFloatBuffer(9*65536);upload.clear();upload.put(builder.data,0,builder.used).flip();glBufferData(GL_ARRAY_BUFFER,upload,GL_STREAM_DRAW);uploaded=builder;uploadedRevision=builder.revision;}
        glUniformMatrix4fv(glGetUniformLocation(program,"Matrix"),false,matrix.get(new float[16]));glUniform1f(glGetUniformLocation(program,"Opacity"),Math.clamp(opacity,0,1));glUniform1f(glGetUniformLocation(program,"Glow"),glow);glUniform1i(glGetUniformLocation(program,"Textured"),mode);glActiveTexture(GL_TEXTURE0);glBindSampler(0,mode==2?fontSampler:texture==0?0:skinSampler);glBindTexture(GL_TEXTURE_2D,texture);glUniform1i(glGetUniformLocation(program,"Skin"),0);glDrawArrays(GL_TRIANGLES,0,builder.vertices());
    }
    private void initialize(){if(program!=0)return;
        int vert=shader(GL_VERTEX_SHADER,"#version 150\nin vec3 Position;in vec2 UV;in vec4 Color;uniform mat4 Matrix;out vec2 TexCoord;out vec4 Tint;void main(){gl_Position=Matrix*vec4(Position,1);TexCoord=UV;Tint=Color;}");
        int frag=shader(GL_FRAGMENT_SHADER,"#version 150\nin vec2 TexCoord;in vec4 Tint;uniform sampler2D Skin;uniform int Textured;uniform float Opacity;uniform float Glow;out vec4 FragColor;void main(){vec4 c=Textured==1?texture(Skin,TexCoord):vec4(1);if(Textured==2){float ink=texture(Skin,TexCoord).r;float halo=0.0;if(Glow>.01){for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)halo+=texture(Skin,TexCoord+vec2(x,y)*1.5/1024.0).r;halo=halo/9.0*Glow*.35;}c.a=max(ink,halo);}c*=Tint;c.a*=Opacity;if(c.a<.01)discard;FragColor=c;}");
        program=glCreateProgram();glAttachShader(program,vert);glAttachShader(program,frag);glBindAttribLocation(program,0,"Position");glBindAttribLocation(program,1,"UV");glBindAttribLocation(program,2,"Color");glBindFragDataLocation(program,0,"FragColor");glLinkProgram(program);glDeleteShader(vert);glDeleteShader(frag);if(glGetProgrami(program,GL_LINK_STATUS)==0)throw new IllegalStateException(glGetProgramInfoLog(program));
        skinSampler=glGenSamplers();glSamplerParameteri(skinSampler,GL_TEXTURE_MIN_FILTER,GL_NEAREST);glSamplerParameteri(skinSampler,GL_TEXTURE_MAG_FILTER,GL_NEAREST);glSamplerParameteri(skinSampler,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glSamplerParameteri(skinSampler,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        fontSampler=glGenSamplers();glSamplerParameteri(fontSampler,GL_TEXTURE_MIN_FILTER,GL_LINEAR);glSamplerParameteri(fontSampler,GL_TEXTURE_MAG_FILTER,GL_LINEAR);glSamplerParameteri(fontSampler,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);glSamplerParameteri(fontSampler,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        vao=glGenVertexArrays();vbo=glGenBuffers();glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,vbo);for(int i=0;i<3;i++)glEnableVertexAttribArray(i);glVertexAttribPointer(0,3,GL_FLOAT,false,36,0L);glVertexAttribPointer(1,2,GL_FLOAT,false,36,12L);glVertexAttribPointer(2,4,GL_FLOAT,false,36,20L);
    }
    private static int shader(int type,String source){int s=glCreateShader(type);glShaderSource(s,source);glCompileShader(s);if(glGetShaderi(s,GL_COMPILE_STATUS)==0)throw new IllegalStateException(glGetShaderInfoLog(s));return s;}
}
