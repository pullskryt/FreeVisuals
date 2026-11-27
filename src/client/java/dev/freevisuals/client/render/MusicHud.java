package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.media.MusicService;
import java.util.Locale;
import dev.freevisuals.client.media.MusicTransport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.glfw.GLFW;

public final class MusicHud {
    public static final float WIDTH=342,HEIGHT=160;
    private static HudSystem.Placed placed;
    private static long placedAt,drawnAt;
    private static final float[] hover=new float[3];
    public static void placed(HudSystem.Placed widget){placed=widget;placedAt=System.nanoTime();}
    public static int actionAt(float localX,float localY){
        if(localY<86||localY>=108)return -1;
        for(int i=0;i<3;i++){float start=WIDTH/2-43+i*31;if(localX>=start&&localX<start+24)return i;}
        return -1;
    }
    public static boolean click(Minecraft c,long window,MouseButtonInfo event,int action){
        if(action!=GLFW.GLFW_PRESS||event.button()!=GLFW.GLFW_MOUSE_BUTTON_LEFT||!(c.screen instanceof ChatScreen)||c.options.hideGui||c.getWindow().handle()!=window||placed==null||System.nanoTime()-placedAt>250_000_000L||!FreeVisualsClient.CONFIG.enabled("musicPlayer"))return false;
        double[] px={0},py={0};GLFW.glfwGetCursorPos(window,px,py);
        float x=(float)(px[0]*c.getWindow().getWidth()/c.getWindow().getScreenWidth()),y=(float)(py[0]*c.getWindow().getHeight()/c.getWindow().getScreenHeight());
        int index=actionAt((x-placed.bounds().x())/placed.scale(),(y-placed.bounds().y())/placed.scale());
        if(index<0)return false;
        if(FreeVisualsClient.MUSIC!=null&&FreeVisualsClient.MUSIC.command(MusicTransport.Command.values()[index]))dev.freevisuals.client.ui.UiSounds.click();
        return true;
    }
    private static void controls(GlassRenderer r,float x,float y,boolean playing){
        long now=System.nanoTime();float dt=drawnAt==0?.016f:Math.clamp((now-drawnAt)/1e9f,0,.05f);drawnAt=now;
        var service=FreeVisualsClient.MUSIC;double[] px={0},py={0};var c=Minecraft.getInstance();boolean interactive=c.screen instanceof ChatScreen&&placed!=null;
        float mx=-1,my=-1;if(interactive){GLFW.glfwGetCursorPos(c.getWindow().handle(),px,py);mx=((float)(px[0]*c.getWindow().getWidth()/c.getWindow().getScreenWidth())-placed.bounds().x())/placed.scale();my=((float)(py[0]*c.getWindow().getHeight()/c.getWindow().getScreenHeight())-placed.bounds().y())/placed.scale();}
        for(int i=0;i<3;i++){
            boolean enabled=service!=null&&service.controls().supported(MusicTransport.Command.values()[i]);
            float bx=x+WIDTH/2-43+i*31,by=y+86;boolean over=interactive&&actionAt(mx,my)==i;
            hover[i]=Motion.approach(hover[i],over&&enabled?1:0,18,dt);
            r.glass(bx,by,24,22,9,hover[i]*.65f);int color=enabled?0xFF000000|FreeVisualsClient.CONFIG.accent():0x707E718B;
            if(i==1&&playing){r.solid(bx+8,by+6,2.5f,10,1,color);r.solid(bx+14,by+6,2.5f,10,1,color);}
            else if(i==1){r.line(bx+9,by+6,bx+16,by+11,1.5f,color);r.line(bx+16,by+11,bx+9,by+16,1.5f,color);r.line(bx+9,by+6,bx+9,by+16,1.5f,color);}
            else{float direction=i==0?-1:1,mid=bx+12;for(int j=0;j<2;j++){float cx=mid+direction*(j*5-2);r.line(cx-direction*3,by+7,cx+direction*2,by+11,1.5f,color);r.line(cx+direction*2,by+11,cx-direction*3,by+15,1.5f,color);}}
        }
    }
    public static void draw(GlassRenderer r,MusicService.Snapshot track,float x,float y){
        int accent=0xFF000000|FreeVisualsClient.CONFIG.accent();long now=System.nanoTime(),position=track.positionAt(now);
        r.glass(x,y,WIDTH,HEIGHT,24,0);
        if(track.cover()!=null)r.cover(track.cover(),x+13,y+13,58,13);
        else{r.glass(x+13,y+13,58,58,13,.12f);r.line(x+39,y+29,x+39,y+51,2,accent);r.line(x+39,y+29,x+50,y+26,2,accent);r.solid(x+31,y+46,9,7,4,accent);}
        marquee(r,track.title(),x+84,y+16,WIDTH-101,13,0xFFF5ECFF,now);
        r.text(r.fit(track.artist(),WIDTH-101,10),x+84,y+37,10,0xFFDCCDEB);
        r.text(r.fit(track.present()?(track.playing()?"Играет":"Пауза")+" · "+track.app():track.status(),WIDTH-101,8.5f),x+84,y+56,8.5f,accent);
        float start=x+14,barY=y+82,barW=WIDTH-28;
        r.solid(start,barY,barW,2,1,0x40D6C0EA);
        if(track.duration()>0)r.solid(start,barY,barW*Math.clamp(position/(float)track.duration(),0,1),2,1,accent);
        r.text(track.hasPosition()?time(position):"--:--",start,y+89,8,0xFFDECEE9);
        String total=track.duration()>0?time(track.duration()):"--:--";r.text(total,x+WIDTH-14-r.textWidth(total,8),y+89,8,0xFFDECEE9);
        controls(r,x,y,track.playing());
        if(track.lyrics().lines().isEmpty()||!track.hasPosition()){
            String status=!track.present()?"Музыка появится здесь":!track.hasPosition()?"Плеер не передаёт позицию":track.status();
            r.centeredText(r.fit(status,WIDTH-32,10),x+16,y+111,WIDTH-32,32,10,0xFFE1CEEF);
        }else{
            var lyrics=track.lyrics();int index=lyrics.indexAt(position);long stamp=index>=0?lyrics.lines().get(index).milliseconds():0;
            float t=Math.clamp((position-stamp)/240f,0,1),ease=t*t*(3-2*t),shift=(1-ease)*17;
            r.scissor(x+14,y+110,WIDTH-28,51);
            for(int i=Math.max(0,index-1);i<=Math.min(lyrics.lines().size()-1,index+1);i++){
                float rowY=y+126+(i-index)*17+shift;int alpha=i==index?(int)(145+110*ease):i==index-1?(int)(255-150*ease):100;
                int color=(alpha<<24)|(i==index?(accent&0xFFFFFF):0xDDCBEA);
                r.centeredText(r.fit(lyrics.text(i),WIDTH-32,11),x+16,rowY-7,WIDTH-32,18,11,color);
            }
            r.endScissor();
        }
    }
    private static String time(long ms){long seconds=Math.max(0,ms/1000);return String.format(Locale.ROOT,"%d:%02d",seconds/60,seconds%60);}
    private static void marquee(GlassRenderer r,String text,float x,float y,float width,float size,int color,long now){
        float full=r.textWidth(text,size);if(full<=width){r.text(text,x,y,size,color);return;}
        // A pause at each end keeps long titles readable.
        double travel=(full-width)/24,cycle=travel*2+3,phase=(now/1e9)%cycle;
        float offset=phase<1.5?0:phase<1.5+travel?(float)((phase-1.5)*24):phase<3+travel?full-width:(float)((cycle-phase)*24);
        r.scissor(x,y-2,width,r.lineHeight(size)+5);r.text(text,x-offset,y,size,color);r.endScissor();
    }
    private MusicHud(){}
}
