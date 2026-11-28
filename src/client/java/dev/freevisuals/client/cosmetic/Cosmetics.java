package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.render.NativeMesh;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import static org.lwjgl.opengl.GL33.*;

/** Local cosmetics, attached to captured head/body bones. No equipment models or textures. */
public final class Cosmetics {
    private record Key(int style,int a,int b,int c){}
    private static final java.util.Map<java.util.UUID,CosmeticWind> WINDS=new java.util.HashMap<>();
    private static final java.util.Map<Key,CosmeticModels.Model> WINGS=new java.util.HashMap<>(),HATS=new java.util.HashMap<>();
    private static Key wingKey,headKey,hatKey;
    private static final java.util.Map<Key,CosmeticModels.Model> HEADS=new java.util.HashMap<>();
    private static CosmeticModels.Model wings,head,hat;
    private static final CosmeticModels.Model cloth=CosmeticModels.empty();
    private static final NativeMesh wingSurface=new NativeMesh(),wingLight=new NativeMesh(),headSurface=new NativeMesh(),headLight=new NativeMesh(),clothSurface=new NativeMesh(),clothLight=new NativeMesh(),hatSurface=new NativeMesh();
    public static void render(Matrix4fc projection,Matrix4fc view){
        var c=net.minecraft.client.Minecraft.getInstance();var pose=AvatarAttachments.current();if(pose!=null)renderOne(projection,view,pose,FreeVisualsClient.CONFIG,c.player);
        for(var remote:AvatarAttachments.remotes())renderOne(projection,view,remote.pose(),remote.settings(),remote.owner());
    }
    private static void renderOne(Matrix4fc projection,Matrix4fc view,AvatarAttachments.Pose pose,dev.freevisuals.client.config.Settings s,net.minecraft.client.player.AbstractClientPlayer owner){
        Matrix4f pv=new Matrix4f(projection).mul(view);
        var client=net.minecraft.client.Minecraft.getInstance();float partial=client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        if(WINDS.size()>96)WINDS.clear();var windState=WINDS.computeIfAbsent(owner.getUUID(),id->new CosmeticWind());
        var rawWind=windState.sample(owner.getPosition(partial),net.minecraft.util.Mth.rotLerp(partial,owner.yBodyRotO,owner.yBodyRot),System.nanoTime());
        float strength=s.enabled("cosmeticWind")?(float)s.value("windStrength")/100:0;
        var wind=new CosmeticWind.Frame(rawWind.back()*strength,rawWind.side()*strength,rawWind.lift()*strength);
        glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(false);glDisable(GL_CULL_FACE);
        if(s.enabled("roosterHat")){normal();Rooster.render(new Matrix4f(pv).mul(pose.head()),pose.time());}
        if(s.enabled("chinaHat")){
            int color=s.enabled("hatAccent")?s.accent():s.integer("hatColor");Key key=new Key(s.integer("hatRadius"),s.integer("hatHeight"),color,s.enabled("hatOutline")?1:0);
            if(HATS.size()>32)HATS.clear();hat=HATS.computeIfAbsent(key,k->CosmeticModels.hat(k.style/100f,k.a/100f,k.b,k.c==1));
            normal();hatSurface.draw(hat.surface(),new Matrix4f(pv).mul(pose.head()),0,(float)s.value("hatOpacity")/100);
        }
        if(s.enabled("cosmeticMantle")){
            int trim=s.enabled("mantleAccent")?s.accent():s.integer("mantleTrim");CosmeticModels.mantle(cloth,s.integer("mantleStyle"),s.integer("mantleColor"),trim,pose.time(),Math.min(1,pose.movement())*(float)s.value("mantleMotion")/100,(float)s.value("mantleLength")/100,s.enabled("mantleCollision")?new MantleCollision(pose.body(),pose.leftLeg(),pose.rightLeg()):null,wind);
            Matrix4f matrix=new Matrix4f(pv).mul(pose.body());normal();clothSurface.draw(cloth.surface(),matrix,0);additive();clothLight.draw(cloth.light(),matrix,0,.65f);
        }
        if(s.enabled("cosmeticWings")){
            int primary=s.enabled("wingsAccent")?s.accent():s.integer("wingsColor"),secondary=s.integer("wingsSecondary");Key key=new Key(s.integer("wingsStyle"),primary,secondary,0);
            if(WINGS.size()>32)WINGS.clear();wings=WINGS.computeIfAbsent(key,k->CosmeticModels.wing(k.style,k.a,k.b));
            float size=(float)s.value("wingsSize")/100,animation=(float)s.value("wingsMotion")/100;
            float flap=(float)Math.sin(pose.time()*1.55f)*(.075f+Math.min(1,pose.movement())*.1f)*animation;
            for(int sign:new int[]{-1,1}){
                Matrix4f matrix=new Matrix4f(pv).mul(pose.body()).translate(sign*.14f,-.2f,.225f).rotateY(sign*(.18f+flap+wind.back()*.9f)).rotateX(-wind.back()*.25f+wind.lift()).rotateZ(sign*.04f+wind.side()*.5f).scale(sign*size,size,size);
                normal();wingSurface.draw(wings.surface(),matrix,0,(float)s.value("wingsOpacity")/100);additive();wingLight.draw(wings.light(),matrix,0,(float)s.value("wingsGlow")/100*.65f);
            }
        }
        if(s.enabled("cosmeticHeadpiece")){
            int color=s.integer("headpieceColor"),accent=s.enabled("headpieceAccent")?s.accent():color;
            for(int style=0;style<5;style++){if(style!=s.integer("headpieceStyle")&&(style>=3||!s.enabled(new String[]{"headHalo","headHorns","headCrown"}[style])))continue;Key key=new Key(style,color,accent,0);
            if(HEADS.size()>64)HEADS.clear();head=HEADS.computeIfAbsent(key,k->CosmeticModels.headpiece(k.style,k.a,k.b));
            float size=(float)s.value("headpieceSize")/100,spin=pose.time()*(float)s.value("headpieceMotion")/100*.25f;
            Matrix4f matrix=new Matrix4f(pv).mul(pose.head()).translate(0,(float)s.value("headpieceOffset")/100,0).scale(size);
            if(key.style==0)matrix.rotateY(spin);normal();headSurface.draw(head.surface(),matrix,0);additive();headLight.draw(head.light(),matrix,0,.5f);
            }
        }
    }
    private static void normal(){glEnable(GL_BLEND);glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);}
    private static void additive(){glBlendFuncSeparate(GL_SRC_ALPHA,GL_ONE,GL_ONE,GL_ONE_MINUS_SRC_ALPHA);}
    private Cosmetics(){}
}
