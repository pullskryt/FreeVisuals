package dev.freevisuals.client.config;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.io.InputStream;

/** Verify selectors against the actual 1.21.11 bytecode, without game startup. */
public final class P1TargetsSmoke {
    private static ClassNode read(String name)throws Exception{try(InputStream in=P1TargetsSmoke.class.getResourceAsStream('/'+name+".class")){if(in==null)throw new AssertionError(name);ClassNode node=new ClassNode();new ClassReader(in).accept(node,0);return node;}}
    private static MethodNode method(ClassNode c,String name,String desc){return c.methods.stream().filter(m->m.name.equals(name)&&m.desc.equals(desc)).findFirst().orElseThrow(()->new AssertionError(c.name+"."+name+desc));}
    private static void call(MethodNode m,String owner,String name,String desc,int expected){int count=0;for(var i:m.instructions)if(i instanceof MethodInsnNode v&&v.owner.equals(owner)&&v.name.equals(name)&&v.desc.equals(desc))count++;if(count!=expected)throw new AssertionError(m.name+" target "+name+": "+count+" != "+expected);}
    public static void main(String[] args)throws Exception{
        var item=read("net/minecraft/client/renderer/entity/ItemEntityRenderer");
        var submit=method(item,"submit","(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V");
        call(submit,"com/mojang/blaze3d/vertex/PoseStack","translate","(FFF)V",1);
        call(submit,"net/minecraft/world/entity/item/ItemEntity","getSpin","(FF)F",1);
        call(submit,item.name,"submitMultipleFromCount","(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V",1);
        method(item,"extractRenderState","(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V");
        var overlay=read("net/minecraft/client/renderer/texture/OverlayTexture");method(overlay,"getTextureView","()Lcom/mojang/blaze3d/textures/GpuTextureView;");
        if(overlay.fields.stream().noneMatch(f->f.name.equals("texture")&&f.desc.equals("Lnet/minecraft/client/renderer/texture/DynamicTexture;")))throw new AssertionError("Overlay texture field changed");
        System.out.println("P1_TARGETS_SMOKE_OK item physics + hurt overlay selectors match Minecraft 1.21.11");
    }
}
