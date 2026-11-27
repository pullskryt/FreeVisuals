package dev.freevisuals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.regex.Pattern;

/** Streamer mode: local-only nickname substitution and masking of /login and /register passwords. */
public final class StreamerMode {
    private static final Pattern LOGIN_COMMAND=Pattern.compile("(?i)^/(?:login|l|register|reg|changepassword|changepass|cp)\\s+.*$");
    private static final String MASK="████████████";

    public static boolean active(){
        var config=FreeVisualsClient.CONFIG;
        return config!=null&&config.enabled("streamerMode");
    }
    public static String displayName(String name){return replaceNickname(name);}
    public static String nickname(){return FreeVisualsClient.CONFIG.streamerNick.isBlank()?"Streamer":FreeVisualsClient.CONFIG.streamerNick;}
    public static String realNickname(){
        var client=Minecraft.getInstance();
        if(client==null)return "";
        return client.player==null?client.getUser().getName():client.player.getGameProfile().name();
    }
    /** Chat display: passwords after /login and /register become a solid bar, own nickname is replaced. */
    public static Component transform(Component component){
        if(!active())return component;
        String plain=component.getString(),masked=maskPassword(plain);
        if(!plain.equals(masked))return Component.literal(masked).withStyle(component.getStyle());
        return replaceComponent(component);
    }
    public static Component replaceComponent(Component component){return active()&&FreeVisualsClient.CONFIG.enabled("streamerNickname")?NicknamePrivacy.replace(component,realNickname(),nickname()):component;}
    public static net.minecraft.util.FormattedCharSequence replaceSequence(net.minecraft.util.FormattedCharSequence sequence){return active()&&FreeVisualsClient.CONFIG.enabled("streamerNickname")?NicknamePrivacy.replace(sequence,realNickname(),nickname()):sequence;}
    public static String replaceNickname(String text){
        return active()&&FreeVisualsClient.CONFIG.enabled("streamerNickname")?NicknamePrivacy.replace(text,realNickname(),nickname()):text;
    }
    public static String maskPassword(String text){
        if(!active()||!FreeVisualsClient.CONFIG.enabled("streamerPasswords")||!LOGIN_COMMAND.matcher(text.strip()).matches())return text;
        int space=text.indexOf(' ');
        return space<0?text:text.substring(0,space+1)+MASK;
    }
    public static int passwordStart(String text){
        if(!active()||!FreeVisualsClient.CONFIG.enabled("streamerPasswords")||!LOGIN_COMMAND.matcher(text.stripLeading()).matches())return -1;
        int start=0;while(start<text.length()&&Character.isWhitespace(text.charAt(start)))start++;while(start<text.length()&&!Character.isWhitespace(text.charAt(start)))start++;while(start<text.length()&&Character.isWhitespace(text.charAt(start)))start++;return start;
    }
    public static String input(String text){int start=passwordStart(text);if(start<0)return text;StringBuilder hidden=new StringBuilder(text.substring(0,start));for(int i=start;i<text.length();i++)hidden.append(Character.isWhitespace(text.charAt(i))?text.charAt(i):'*');return hidden.toString();}
    /** Tab list: fill in the fallback name and scrub server-provided display names. */
    public static Component tab(Component original,String profileName){
        if(!active()||!FreeVisualsClient.CONFIG.enabled("streamerNickname")||!profileName.equalsIgnoreCase(realNickname()))return original;
        // Keep null so vanilla can still apply the scoreboard team prefix/suffix.
        return original==null?null:replaceComponent(original);
    }
    private StreamerMode(){}
}
