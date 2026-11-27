package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.HudElement;
import dev.freevisuals.client.ui.HudEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.*;

/** One row per nearby player: skin head, name, meters and an arrow that turns toward them with blur. */
public final class NearHud {
    public static final int WIDTH=188,ROW=22,PAD=9;
    private static List<AbstractClientPlayer> cached=List.of();private static long refreshed;private static Object cachedLevel;
    private static final int TEXT=0xFFF1E7FA,MUTED=0xFFDDD0E9;
    private static final Map<UUID,float[]> ARROWS=new HashMap<>();
    public static int height(int rows){return rows*ROW+PAD*2;}

    private static void arrow(GlassRenderer r,float cx,float cy,float angle,float size,int argb){
        double radians=Math.toRadians(angle);
        float forwardX=(float)Math.sin(radians),forwardY=-(float)Math.cos(radians);
        float rightX=(float)Math.cos(radians),rightY=(float)Math.sin(radians);
        float tipX=cx+forwardX*size,tipY=cy+forwardY*size;
        float baseX=cx-forwardX*size*.45f,baseY=cy-forwardY*size*.45f,wing=size*.65f;
        r.line(baseX-rightX*wing,baseY-rightY*wing,tipX,tipY,1.4f,argb);
        r.line(baseX+rightX*wing,baseY+rightY*wing,tipX,tipY,1.4f,argb);
    }

    public static void renderGui(GuiGraphics graphics){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;
        boolean editor=c.screen instanceof HudEditorScreen;
        if(s==null||!s.enabled("nearHud")||c.player==null||c.level==null||c.options.hideGui||c.screen!=null&&!editor)return;
        List<AbstractClientPlayer> players;
        if(editor)players=List.of(c.player);
        else{long time=System.nanoTime();if(!s.enabled("optHudRefresh")||cachedLevel!=c.level||time-refreshed>200_000_000L){cached=List.copyOf(nearby(c));refreshed=time;cachedLevel=c.level;}players=cached.stream().filter(p->p.isAlive()&&!p.isRemoved()&&!p.isInvisibleTo(c.player)&&p.distanceTo(c.player)<=s.value("nearRange")).limit(s.integer("nearRows")).toList();if(players.isEmpty())return;}
        var self=c.player.position();
        long now=System.nanoTime();
        int count=players.size();
        String[] names=new String[count];String[] meters=new String[count];
        float[] angles=new float[count],deltas=new float[count];
        boolean[] blurred=new boolean[count];
        Map<UUID,float[]> states=new HashMap<>();
        for(int i=0;i<count;i++){
            var player=players.get(i);
            names[i]=player.getName().getString();
            meters[i]=String.format(Locale.ROOT,"%.0f м",player.position().distanceTo(self));
            float target=0;
            if(!editor&&player!=c.player){
                double dx=player.getX()-self.x,dz=player.getZ()-self.z;
                if(dx*dx+dz*dz>=.25){
                    double bearing=Math.toDegrees(Math.atan2(dx,-dz));
                    target=(float)Math.IEEEremainder(bearing-(c.player.getYRot()+180),360);
                }
            }
            var state=ARROWS.get(player.getUUID());
            float previous=state==null?target:state[0],angle=previous;
            if(state!=null&&s.enabled("animations")&&state[2]!=0)angle=Motion.angle(previous,target,16,Math.min(.1f,(now-state[2])/1e9f));
            deltas[i]=angle-previous;
            blurred[i]=Math.abs(deltas[i])>.05f&&s.enabled("motionBlurEnabled")&&state!=null&&now-state[1]<250_000_000L;
            angles[i]=angle;
            states.put(player.getUUID(),new float[]{angle,Math.abs(deltas[i])>.05f?now:state==null?0:state[1],now});
        }
        ARROWS.clear();ARROWS.putAll(states);
        float guiScale=c.getWindow().getWidth()/(float)graphics.guiWidth(),scale=HudSystem.density()*(float)s.placement(HudElement.NEAR).scale();
        float h=height(count);
        float fit=Math.min(1,Math.min((c.getWindow().getWidth()-16)/(WIDTH*scale),(c.getWindow().getHeight()-16)/(h*scale)));if(fit<1)scale*=fit*.99f;
        var bounds=s.placement(HudElement.NEAR).resolve(c.getWindow().getWidth(),c.getWindow().getHeight(),WIDTH*scale,h*scale);
        float x=bounds.x()/guiScale,y=bounds.y()/guiScale,k=scale/guiScale;
        int accent=0xFF000000|s.accent();
        if(!GuiStyles.hudRegion(graphics,"near_hud",x-3,y-3,WIDTH*k+6,h*k+6,0,0,r->{
            r.panel(x,y,WIDTH*k,h*k,12*k,0);
            for(int i=0;i<count;i++){
                float rowY=y+(PAD+i*ROW)*k;
                float meterWidth=r.textWidth(meters[i],10.5f*k);
                float top=r.centeredTop(names[i]+meters[i],rowY,ROW*k,10.5f*k);
                float arrowX=x+(WIDTH-PAD-9)*k,arrowY=rowY+11*k;
                if(blurred[i])for(int ghost=6;ghost>=1;ghost--){float t=ghost/6f;arrow(r,arrowX,arrowY,angles[i]-deltas[i]*t,6*k,((int)(22*(1-t*.7))<<24)|(accent&0xFFFFFF));}
                arrow(r,arrowX,arrowY,angles[i],6*k,accent);
                r.text(meters[i],arrowX-6*k-meterWidth,top,10.5f*k,MUTED);
                float nameSpace=(WIDTH-PAD-10-18-6-12-16-6-meterWidth-6)*k;
                r.text(r.fit(dev.freevisuals.client.StreamerMode.displayName(names[i]),nameSpace,10.5f*k),x+34*k,top,10.5f*k,TEXT);
            }
        }))return;
        graphics.pose().pushMatrix();graphics.pose().translate(x,y);graphics.pose().scale(k,k);
        for(int i=0;i<count;i++){
            var skin=players.get(i).getSkin().body().texturePath();
            int yy=PAD+i*ROW+2;
            for(int row=0;row<18;row++){float dy=Math.max(0,4-Math.min(row+.5f,17.5f-row));int inset=(int)Math.ceil(4-Math.sqrt(Math.max(0,16-dy*dy)));graphics.enableScissor(10+inset,yy+row,28-inset,yy+row+1);
                graphics.blit(RenderPipelines.GUI_TEXTURED,skin,10,yy,8,8,18,18,8,8,64,64);graphics.blit(RenderPipelines.GUI_TEXTURED,skin,10,yy,40,8,18,18,8,8,64,64);graphics.disableScissor();}

        }
        graphics.pose().popMatrix();
    }
    private static List<AbstractClientPlayer> nearby(Minecraft client){
        double range=FreeVisualsClient.CONFIG.value("nearRange");
        List<AbstractClientPlayer> players=new ArrayList<>(client.level.players());
        players.removeIf(p->p==client.player||!p.isAlive()||p.isSpectator()||p.isInvisibleTo(client.player)||p.position().distanceTo(client.player.position())>range);
        players.sort(Comparator.comparingDouble(p->p.position().distanceTo(client.player.position())));
        int rows=FreeVisualsClient.CONFIG.integer("nearRows");
        return players.size()>rows?players.subList(0,rows):players;
    }
    private NearHud(){}
}
