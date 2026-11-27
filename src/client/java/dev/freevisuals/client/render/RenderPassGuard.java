package dev.freevisuals.client.render;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Quarantines a broken optional render pass without disabling neighbouring effects. */
public final class RenderPassGuard {
    private final Consumer<Throwable> report;
    private boolean failed;
    public RenderPassGuard(Consumer<Throwable> report){this.report=report;}
    public boolean prepare(BooleanSupplier action){
        if(failed)return false;
        try{return action.getAsBoolean();}catch(Throwable error){failed=true;report.accept(error);return false;}
    }
    public void render(Runnable action){prepare(()->{action.run();return true;});}
    public void reset(){failed=false;}
}
