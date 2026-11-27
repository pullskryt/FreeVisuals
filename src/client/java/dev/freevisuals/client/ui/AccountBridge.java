package dev.freevisuals.client.ui;

import dev.freevisuals.client.FreeVisualsClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Optional screen integration: IAS retains all account storage and authentication. */
public final class AccountBridge {
    public static boolean installed(){return FabricLoader.getInstance().isModLoaded("ias");}
    public static void open(Screen parent){
        var c=Minecraft.getInstance();
        if(installed())try{
            Class<?> type=Class.forName("ru.vidtu.ias.screen.AccountScreen");
            c.setScreen((Screen)type.getConstructor(Screen.class).newInstance(parent));return;
        }catch(ReflectiveOperationException|LinkageError error){FreeVisualsClient.LOG.error("Could not open In-Game Account Switcher",error);}
        c.setScreen(new AlertScreen(()->c.setScreen(parent),Component.literal("Аккаунты"),Component.literal(installed()?"Не удалось открыть IAS. Проверь версию мода для Fabric 1.21.11.":"Добавь In-Game Account Switcher для Fabric 1.21.11 в папку mods. После перезапуска здесь откроется его меню.")));
    }
    private AccountBridge(){}
}
