package dev.freevisuals.client.config;

import com.google.gson.JsonParser;
import dev.freevisuals.client.mixin.FreeVisualsMixinPlugin;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.objectweb.asm.*;

/** No game launch: verify renderer selection and the actual vanilla injection target. */
public final class SodiumCompatibilitySmoke {
    public static void main(String[] args) throws Exception {
        try (var stream = SodiumCompatibilitySmoke.class.getResourceAsStream("/freevisuals.client.mixins.json")) {
            if (stream == null) throw new AssertionError("Mixin config missing");
            var config = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!config.get("plugin").getAsString().equals(FreeVisualsMixinPlugin.class.getName()))
                throw new AssertionError("Compatibility plugin not registered");
            int skipped = 0, vanilla = 0;
            for (var entry : config.getAsJsonArray("client")) {
                String mixin = config.get("package").getAsString() + "." + entry.getAsString();
                if (!FreeVisualsMixinPlugin.compatible(mixin, false)) throw new AssertionError("Vanilla mixin disabled: " + mixin);
                vanilla++;
                if (!FreeVisualsMixinPlugin.compatible(mixin, true)) {
                    skipped++;
                    if (!mixin.endsWith(".LevelRendererMixin")) throw new AssertionError("Unrelated mixin disabled: " + mixin);
                }
            }
            if (vanilla < 40 || skipped != 1) throw new AssertionError("Wrong selection: " + vanilla + "/" + skipped);
        }
        try (var stream = FreeVisualsMixinPlugin.class.getResourceAsStream("/dev/freevisuals/client/mixin/FreeVisualsMixinPlugin.class")) {
            new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exceptions) {
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override public void visitMethodInsn(int op, String owner, String name, String desc, boolean itf) {
                            if (owner.startsWith("net/minecraft/") || owner.startsWith("org/lwjgl/"))
                                throw new AssertionError("Plugin loads renderer: " + owner);
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        boolean[] found = {false};
        try (var stream = SodiumCompatibilitySmoke.class.getResourceAsStream("/net/minecraft/client/renderer/LevelRenderer.class")) {
            new ClassReader(stream).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] exceptions) {
                    if (!name.equals("prepareChunkRenders")) return null;
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override public void visitMethodInsn(int op, String owner, String name, String desc, boolean itf) {
                            if (owner.equals("net/minecraft/client/renderer/DynamicUniforms$ChunkSectionInfo") && name.equals("<init>") && desc.equals("(Lorg/joml/Matrix4fc;IIIFII)V")) found[0] = true;
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        if (!found[0]) throw new AssertionError("Vanilla chunk hook missing");
        System.out.println("SODIUM_COMPATIBILITY_OK only vanilla chunk hook skipped with Sodium; all other mixins preserved; plugin has no renderer access; vanilla target verified");
    }
}
