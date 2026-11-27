package dev.freevisuals.client.cosmetic;

import dev.freevisuals.client.render.RenderPassGuard;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/** Uses the real 1.21.11 collision constructors and voxel raycast; no game/window/world startup. */
public final class LivePetSmoke {
    private static void check(boolean pass,String message){if(!pass)throw new AssertionError(message);}
    public static void main(String[] args){
        SharedConstants.tryDetectVersion();Bootstrap.bootStrap();
        boolean reproduced=false;
        try{new ClipContext(Vec3.ZERO,new Vec3(0,-1,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,(net.minecraft.world.entity.Entity)null);}catch(NullPointerException expected){reproduced=true;}
        check(reproduced,"Original log failure was not reproduced against the actual 1.21.11 constructor");
        BlockGetter terrain=new BlockGetter(){
            public int getHeight(){return 384;}
            public int getMinY(){return -64;}
            public BlockEntity getBlockEntity(BlockPos pos){return null;}
            public BlockState getBlockState(BlockPos pos){return pos.getY()!=0||pos.getX()<0?Blocks.AIR.defaultBlockState():pos.getX()==2?Blocks.OAK_SLAB.defaultBlockState():Blocks.STONE.defaultBlockState();}
            public FluidState getFluidState(BlockPos pos){return Fluids.EMPTY.defaultFluidState();}
        };
        var block=terrain.clip(PetWalker.groundRay(.5,.5,3,-2));check(block.getType()==HitResult.Type.BLOCK&&Math.abs(block.getLocation().y-1)<.00001,"Live Pet cannot find the top of a full block");
        var slab=terrain.clip(PetWalker.groundRay(2.5,.5,3,-2));check(slab.getType()==HitResult.Type.BLOCK&&Math.abs(slab.getLocation().y-.5)<.00001,"Live Pet ignores slab collision height");
        check(terrain.clip(PetWalker.groundRay(-2.5,.5,3,-2)).getType()==HitResult.Type.MISS,"Air was treated as supporting ground");
        var errors=new ArrayList<Throwable>();var pet=new RenderPassGuard(errors::add);var cosmetics=new AtomicInteger();
        boolean ready=pet.prepare(()->{throw new NullPointerException("Injected pet failure");});if(ready)pet.render(()->{throw new AssertionError("Failed preparation must not draw");});cosmetics.incrementAndGet();
        check(!ready&&cosmetics.get()==1&&errors.size()==1,"Pet error prevented another cosmetic pass");
        pet.prepare(()->{throw new AssertionError("Disabled pass retried every frame");});check(errors.size()==1,"Pet error is logged repeatedly every frame");
        pet.reset();check(pet.prepare(()->true),"Toggling the pet cannot recover its isolated pass");
        pet.render(()->{throw new IllegalStateException("Injected mesh failure");});cosmetics.incrementAndGet();check(errors.size()==2&&cosmetics.get()==2,"Mesh failure escaped into unrelated cosmetics");
        pet.reset();var renders=new AtomicInteger();pet.render(renders::incrementAndGet);check(renders.get()==1,"Healthy pet render did not recover");
        System.out.println("LIVE_PET_SMOKE_OK original NPE reproduced; real block/slab/air raycasts passed; pet prepare/render failure isolation and recovery passed");
    }
}
