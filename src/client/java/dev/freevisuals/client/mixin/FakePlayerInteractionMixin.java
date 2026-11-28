package dev.freevisuals.client.mixin;
import dev.freevisuals.client.FakePlayers;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(MultiPlayerGameMode.class)
public abstract class FakePlayerInteractionMixin {
 @Inject(method="attack",at=@At("HEAD"),cancellable=true)
 private void freevisuals$attack(Player player,Entity target,CallbackInfo ci){if(target instanceof Player && dev.freevisuals.client.FreeVisualsClient.ROOMS!=null && dev.freevisuals.client.FreeVisualsClient.ROOMS.blocks(target.getUUID())){ci.cancel();return;}if(FakePlayers.isFake(target)){FakePlayers.hit();player.resetAttackStrengthTicker();ci.cancel();}}
 @Inject(method="interact",at=@At("HEAD"),cancellable=true)
 private void freevisuals$interact(Player player,Entity target,InteractionHand hand,CallbackInfoReturnable<InteractionResult> ci){if(FakePlayers.isFake(target))ci.setReturnValue(InteractionResult.SUCCESS);}
 @Inject(method="interactAt",at=@At("HEAD"),cancellable=true)
 private void freevisuals$interactAt(Player player,Entity target,EntityHitResult hit,InteractionHand hand,CallbackInfoReturnable<InteractionResult> ci){if(FakePlayers.isFake(target))ci.setReturnValue(InteractionResult.SUCCESS);}
}
