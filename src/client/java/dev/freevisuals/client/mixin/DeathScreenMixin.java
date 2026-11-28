package dev.freevisuals.client.mixin;
import dev.freevisuals.client.FreeVisualsClient;import dev.freevisuals.client.ui.DeathPanel;
import net.minecraft.client.gui.screens.*;import net.minecraft.client.gui.components.Button;import net.minecraft.client.gui.GuiGraphics;import net.minecraft.client.player.LocalPlayer;import net.minecraft.client.input.*;import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;import java.util.*;
@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin extends Screen {
 @Shadow @Final private List<Button> exitButtons;@Shadow @Final private boolean hardcore;@Shadow @Final private Component causeOfDeath;@Shadow @Final private LocalPlayer player;
 @Unique private DeathPanel fv$panel;@Unique private int fv$ticks;@Unique private final dev.freevisuals.client.ui.RespawnCountdown fv$countdown=new dev.freevisuals.client.ui.RespawnCountdown();
 protected DeathScreenMixin(Component title){super(title);}
 @Inject(method="init",at=@At("TAIL"))private void fv$init(CallbackInfo ci){fv$ticks=0;fv$countdown.reset();fv$panel=null;if(FreeVisualsClient.CONFIG!=null&&FreeVisualsClient.CONFIG.enabled("customDeathMenu")){fv$panel=new DeathPanel(exitButtons,causeOfDeath==null?"":causeOfDeath.getString(),hardcore,player.getScore());clearWidgets();for(var b:fv$panel.init(width,height))addRenderableWidget(b);}}
 @Inject(method="tick",at=@At("TAIL"))private void fv$tick(CallbackInfo ci){var config=FreeVisualsClient.CONFIG;boolean ready=!exitButtons.isEmpty()&&exitButtons.getFirst().active;boolean respawn=fv$countdown.tick(config!=null&&config.enabled("autoRespawn"),hardcore,ready,config==null?1500:config.value("respawnDelay"));fv$ticks=fv$countdown.ticks();if(respawn)exitButtons.getFirst().onPress(new KeyEvent(257,0,0));}
 @Inject(method="render",at=@At("HEAD"),cancellable=true)private void fv$render(GuiGraphics g,int mx,int my,float dt,CallbackInfo ci){if(fv$panel!=null){fv$panel.render(g,mx,my,fv$ticks);ci.cancel();}}
 @Inject(method="renderBackground",at=@At("HEAD"),cancellable=true)private void fv$background(GuiGraphics g,int mx,int my,float dt,CallbackInfo ci){if(fv$panel!=null)ci.cancel();}
 @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)private void fv$click(MouseButtonEvent event,boolean doubled,CallbackInfoReturnable<Boolean> cir){if(fv$panel!=null)cir.setReturnValue(super.mouseClicked(event,doubled));}
}
