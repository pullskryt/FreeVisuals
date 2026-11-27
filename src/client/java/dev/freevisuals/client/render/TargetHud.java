package dev.freevisuals.client.render;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.HudElement;
import dev.freevisuals.client.ui.GlassScreen;
import dev.freevisuals.client.ui.HudEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;
import java.util.*;

/** Skin and equipment are rendered by Minecraft, on top of the native glass background. */
public final class TargetHud {
    public static final int WIDTH=264,HEIGHT=96;
    private static final int[] SLOT_X={12,57,90,123,156,225};
    private static AbstractClientPlayer current;
    private static UUID previousId;
    private static float shownHealth;
    private static long sampledAt;
    public static AbstractClientPlayer pick(Minecraft client){
        if(client.player==null||client.level==null)return null;
        var camera=client.gameRenderer.getMainCamera();Vec3 origin=camera.position();
        double range=FreeVisualsClient.CONFIG.value("targetRange");Vector3f forward=new Vector3f(camera.forwardVector());Vec3 end=origin.add(forward.x*range,forward.y*range,forward.z*range);
        var wall=client.level.clip(new ClipContext(origin,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,client.player));
        double blockDistance=wall.getType()==HitResult.Type.MISS?range:origin.distanceTo(wall.getLocation());
        float partial=client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        AbstractClientPlayer closest=null;double nearest=Math.min(range,blockDistance)-.00001;
        AABB query=new AABB(origin,end).inflate(1);
        for(var player:client.level.getEntitiesOfClass(AbstractClientPlayer.class,query,p->p!=client.player&&p.isAlive()&&!p.isSpectator()&&!p.isInvisibleTo(client.player))){
            Vec3 interpolation=player.getPosition(partial).subtract(player.position());AABB box=player.getBoundingBox().move(interpolation);
            var hit=box.clip(origin,end);double distance=box.contains(origin)?0:hit.map(origin::distanceTo).orElse(Double.POSITIVE_INFINITY);
            if(distance<nearest){nearest=distance;closest=player;}
        }
        return closest;
    }

    public static boolean available(boolean editor){
        var c=Minecraft.getInstance();current=editor?pick(c):TargetFocus.held(c)?TargetFocus.target(c):null;
        if(current==null&&editor)current=c.player;
        return current!=null||editor;
    }
    public static void renderGui(GuiGraphics graphics){
        var c=Minecraft.getInstance();var s=FreeVisualsClient.CONFIG;
        boolean editor=c.screen instanceof HudEditorScreen;
        if(s==null||!s.enabled("targetHud")||c.player==null||c.options.hideGui||c.screen!=null&&!editor||!available(editor))return;
        var player=current;if(player==null)return;
        float guiScale=c.getWindow().getWidth()/(float)graphics.guiWidth(),scale=HudSystem.density()*(float)s.placement(HudElement.TARGET).scale();
        float fit=Math.min(1,Math.min((c.getWindow().getWidth()-16)/(WIDTH*scale),(c.getWindow().getHeight()-16)/(HEIGHT*scale)));if(fit<1)scale*=fit*.99f;
        var bounds=s.placement(HudElement.TARGET).resolve(c.getWindow().getWidth(),c.getWindow().getHeight(),WIDTH*scale,HEIGHT*scale);
        float x=bounds.x()/guiScale,y=bounds.y()/guiScale,k=scale/guiScale;
        try(var transition=HudTransitions.gui(HudElement.TARGET,x-3,y-3,WIDTH*k+6,HEIGHT*k+6,editor)){
        long now=System.nanoTime();float dt=sampledAt==0?1:Math.min(.1f,(now-sampledAt)/1e9f);sampledAt=now;
        if(!player.getUUID().equals(previousId)){shownHealth=player.getHealth();previousId=player.getUUID();}
        else shownHealth=s.enabled("animations")?Motion.approach(shownHealth,player.getHealth(),12,dt):player.getHealth();
        float maximum=Math.max(1,player.getMaxHealth()),health=Math.clamp(shownHealth/maximum,0,1);int accent=0xFF000000|s.accent();
        String hp=String.format(Locale.ROOT,"%.0f / %.0f HP",player.getHealth(),maximum)+(player.getAbsorptionAmount()>0?String.format(Locale.ROOT,"  +%.0f",player.getAbsorptionAmount()):"");
        if(!GuiStyles.hudRegion(graphics,"target_hud",x-3,y-3,WIDTH*k+6,HEIGHT*k+6,0,0,r->{
            r.panel(x,y,WIDTH*k,HEIGHT*k,17*k,0);
            r.solid(x+10*k,y+10*k,40*k,40*k,8*k,0x18FFFFFF);
            r.text(r.fit(dev.freevisuals.client.StreamerMode.displayName(player.getName().getString()),191*k,12*k),x+59*k,y+11*k,12*k,0xFFF3E8FD);
            r.text(hp,x+59*k,y+29*k,9*k,0xFFD9CCE9);
            r.solid(x+59*k,y+44*k,191*k,4*k,2*k,0x30FFFFFF);
            r.solid(x+59*k,y+44*k,Math.max(0,191*health)*k,4*k,2*k,accent);
            r.text("ЛЕВАЯ",x+12*k,y+53*k,6.5f*k,0xFFBBA9CF);r.centeredText("БРОНЯ",x+57*k,y+51*k,123*k,10*k,6.5f*k,0xFFBBA9CF);r.text("ПРАВАЯ",x+225*k,y+53*k,6.5f*k,0xFFBBA9CF);
            for(int offset:SLOT_X)r.glass(x+offset*k,y+63*k,24*k,24*k,6*k,0);
        }))return;
        graphics.pose().pushMatrix();graphics.pose().translate(x,y);graphics.pose().scale(k,k);
        var skin=player.getSkin().body().texturePath();
        graphics.blit(RenderPipelines.GUI_TEXTURED,skin,12,12,8,8,36,36,8,8,64,64);
        graphics.blit(RenderPipelines.GUI_TEXTURED,skin,12,12,40,8,36,36,8,8,64,64);
        ItemStack main=player.getMainHandItem(),off=player.getOffhandItem();boolean right=player.getMainArm()==HumanoidArm.RIGHT;
        ItemStack[] equipment={right?off:main,player.getItemBySlot(EquipmentSlot.HEAD),player.getItemBySlot(EquipmentSlot.CHEST),player.getItemBySlot(EquipmentSlot.LEGS),player.getItemBySlot(EquipmentSlot.FEET),right?main:off};
        for(int i=0;i<equipment.length;i++){int xx=SLOT_X[i]+4,yy=67;graphics.renderItem(player,equipment[i],xx,yy,i);graphics.renderItemDecorations(c.font,equipment[i],xx,yy);}
        graphics.pose().popMatrix();
        }
    }
    private TargetHud(){}
}
