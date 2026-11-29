package dev.freevisuals.client.online;
import dev.freevisuals.client.FreeVisualsClient;
import dev.freevisuals.client.config.Settings;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import java.util.UUID;
public final class OnlineCosmetics {
 public static Settings profile(UUID uuid){var service=FreeVisualsClient.ONLINE;var s=FreeVisualsClient.CONFIG;return service==null||s==null||!s.enabled("online")||!s.enabled("onlineCosmetics")?null:service.profile(uuid);}
 public static Component badge(Component name,UUID uuid){var service=FreeVisualsClient.ONLINE;var s=FreeVisualsClient.CONFIG;if(name==null||service==null||s==null||!s.enabled("online")||!s.enabled("onlineBadge")||!service.present(uuid))return name;return Component.empty().append(Component.literal(service.legit(uuid)?"\uE701":"\uE700").withStyle(Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("freevisuals","wings"))).withColor(0xBD86FF))).append(Component.literal(" ")).append(name);}
 private OnlineCosmetics(){}
}
