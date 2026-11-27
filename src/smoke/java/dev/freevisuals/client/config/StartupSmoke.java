package dev.freevisuals.client.config;

import org.objectweb.asm.*;
import java.io.InputStream;

/** Prevents window/OpenGL access during Fabric's pre-window client entrypoint. */
public final class StartupSmoke {
    public static void main(String[] args)throws Exception {
        boolean[] registered={false},checked={false};
        try(InputStream input=StartupSmoke.class.getResourceAsStream("/dev/freevisuals/client/FreeVisualsClient.class")){
            if(input==null)throw new AssertionError("Client class missing");
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9){
                @Override public MethodVisitor visitMethod(int access,String name,String descriptor,String signature,String[] exceptions){
                    if(!name.equals("onInitializeClient"))return null;
                    checked[0]=true;
                    return new MethodVisitor(Opcodes.ASM9){
                        @Override public void visitFieldInsn(int opcode,String owner,String field,String descriptor){if(owner.endsWith("ClientLifecycleEvents")&&field.equals("CLIENT_STARTED"))registered[0]=true;}
                        @Override public void visitMethodInsn(int opcode,String owner,String method,String descriptor,boolean isInterface){
                            if(owner.equals("net/minecraft/client/Minecraft")||owner.equals("com/mojang/blaze3d/platform/Window")||owner.startsWith("org/lwjgl/opengl/")||owner.equals("org/lwjgl/glfw/GLFW"))throw new AssertionError("Pre-window entrypoint accesses renderer/window: "+owner+"."+method);
                        }
                    };
                }
            },ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        }
        if(!checked[0]||!registered[0])throw new AssertionError("Deferred CLIENT_STARTED hook missing");
        System.out.println("STARTUP_SMOKE_OK no window/GL access in client entrypoint; migration deferred to CLIENT_STARTED");
    }
}
