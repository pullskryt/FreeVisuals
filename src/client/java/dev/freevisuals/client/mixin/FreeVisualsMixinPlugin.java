package dev.freevisuals.client.mixin;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Sodium replaces the vanilla chunk draw path, including its uniform allocation. */
public final class FreeVisualsMixinPlugin implements IMixinConfigPlugin {
    private static final String VANILLA_CHUNKS = "dev.freevisuals.client.mixin.LevelRendererMixin";

    public static boolean compatible(String mixinClassName, boolean sodiumLoaded) {
        return !sodiumLoaded || !VANILLA_CHUNKS.equals(mixinClassName);
    }

    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return compatible(mixinClassName, FabricLoader.getInstance().isModLoaded("sodium"));
    }
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
