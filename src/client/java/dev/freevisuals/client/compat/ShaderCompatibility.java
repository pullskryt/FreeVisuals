package dev.freevisuals.client.compat;
import java.lang.invoke.*;import java.util.function.BooleanSupplier;
/** Optional Iris API. The shadow flag must be queried per pass, never cached for a whole frame. */
public final class ShaderCompatibility {
 private static final BooleanSupplier SHADOW=resolve();
 private static BooleanSupplier resolve(){try{Class<?> api=Class.forName("net.irisshaders.iris.api.v0.IrisApi");return query(api,api.getMethod("getInstance").invoke(null));}catch(ClassNotFoundException absent){return ()->false;}catch(ReflectiveOperationException|LinkageError error){dev.freevisuals.client.FreeVisualsClient.LOG.warn("Iris shadow-pass API unavailable",error);return ()->false;}}
 static BooleanSupplier query(Class<?> api,Object instance)throws ReflectiveOperationException{MethodHandle method=MethodHandles.publicLookup().unreflect(api.getMethod("isRenderingShadowPass")).bindTo(instance);return new BooleanSupplier(){private boolean failed;public boolean getAsBoolean(){try{return (boolean)method.invokeExact();}catch(Throwable error){if(!failed){failed=true;dev.freevisuals.client.FreeVisualsClient.LOG.warn("Iris shadow-pass query failed",error);}return false;}}};}
 public static boolean shadowPass(){return SHADOW.getAsBoolean();}
 private ShaderCompatibility(){}
}
