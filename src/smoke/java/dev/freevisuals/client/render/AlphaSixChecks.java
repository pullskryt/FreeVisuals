package dev.freevisuals.client.render;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
public final class AlphaSixChecks {
 private static void check(boolean x,String why){if(!x)throw new AssertionError(why);}
 private static void method(String type,String name,String desc)throws Exception{try(var in=AlphaSixChecks.class.getResourceAsStream("/"+type+".class")){var node=new ClassNode();new ClassReader(in).accept(node,0);check(node.methods.stream().anyMatch(m->m.name.equals(name)&&m.desc.equals(desc)),name+desc);}}
 public static void main(String[] args)throws Exception{
 var blur=PasswordBlur.raster("Password123");int soft=0,opaque=0;for(int pixel:blur.argb()){int alpha=pixel>>>24;if(alpha>0&&alpha<255)soft++;if(alpha==255)opaque++;}check(soft>300&&opaque<soft,"Password not actually blurred");check(PasswordBlur.raster("Password123")==blur,"Repeated frames rerasterize password");
 method("net/minecraft/client/renderer/entity/player/AvatarRenderer","shouldShowName","(Lnet/minecraft/world/entity/Avatar;D)Z");String owner="net/minecraft/client/gui/Gui",base="(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/entity/player/Player;";method(owner,"renderArmor",base+"IIII)V");method(owner,"renderFood",base+"II)V");method(owner,"renderHearts",base+"IIIIFIIIZ)V");
 System.out.println("ALPHA6_CHECKS_OK actual password Gaussian pixels and cache; native self name tag and all three vital render selectors");
 }
}
