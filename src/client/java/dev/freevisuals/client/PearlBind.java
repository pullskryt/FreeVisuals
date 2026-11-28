package dev.freevisuals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

/** One ordinary use action, then the original slot is restored even on failure. */
public final class PearlBind {
    private static boolean held;private static long lastUse;
    public static void tick(Minecraft c){int key=FreeVisualsClient.CONFIG.pearlKey;boolean down=key>=32&&FreeVisualsClient.down(key);if(down&&!held)use(c);held=down;}
    public static boolean mouse(int button,int action){var s=FreeVisualsClient.CONFIG;return s!=null&&s.pearlKey==-100-button&&action==1&&use(Minecraft.getInstance());}
    public static boolean scroll(double amount){var s=FreeVisualsClient.CONFIG;return s!=null&&amount!=0&&s.pearlKey==(amount>0?-110:-111)&&use(Minecraft.getInstance());}
    public static boolean use(Minecraft c){
        var s=FreeVisualsClient.CONFIG;if(!s.enabled("pearlBind")||c.player==null||c.level==null||c.gameMode==null||c.screen!=null||!c.isWindowActive()||Freecam.active()||c.player.isSpectator()||!c.player.isAlive()||c.player.isUsingItem())return false;
        long now=System.nanoTime();if(now-lastUse<250_000_000L)return true;
        var inv=c.player.getInventory();int slot=-1;
        for(int i=0;i<9;i++)if(inv.getItem(i).is(Items.ENDER_PEARL)){slot=i;break;}
        if(slot<0||c.player.getCooldowns().isOnCooldown(inv.getItem(slot)))return false;
        int original=inv.getSelectedSlot();lastUse=now;
        try{inv.setSelectedSlot(slot);c.player.connection.send(new ServerboundSetCarriedItemPacket(slot));c.gameMode.useItem(c.player,InteractionHand.MAIN_HAND);}
        finally{inv.setSelectedSlot(original);c.player.connection.send(new ServerboundSetCarriedItemPacket(original));}
        return true;
    }
    private PearlBind(){}
}
