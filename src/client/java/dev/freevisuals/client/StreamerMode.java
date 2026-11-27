package dev.freevisuals.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.regex.Pattern;

/** Streamer mode: local-only nickname substitution and masking of /login and /register passwords. */
public final class StreamerMode {
    private static final Pattern LOGIN_COMMAND=Pattern.compile("(?i)^/(?:login|l|register|reg|changepassword|changepass|cp)\\s+.*$");
    private static Pattern names;private static long refreshed;
    private static final String MASK="████████████";

    public static boolean active(){
        var config=FreeVisualsClient.CONFIG;
        return config!=null&&config.enabled("streamerMode");
    }
    public static String displayName(String name){return active()&&FreeVisualsClient.CONFIG.enabled("streamerNickname")?nickname():name;}
    public static String nickname(){return FreeVisualsClient.CONFIG.streamerNick.isBlank()?"Streamer":FreeVisualsClient.CONFIG.streamerNick;}
    public static String realNickname(){
        var client=Minecraft.getInstance();
        return client.player==null?client.getUser().getName():client.player.getGameProfile().name();
    }
    /** Chat display: passwords after /login and /register become a solid bar, own nickname is replaced. */
    public static Component transform(Component component){
        if(!active())return component;
        String plain=component.getString(),changed=replaceNickname(maskPassword(plain));
        return changed.equals(plain)?component:Component.literal(changed).withStyle(component.getStyle());
    }
    public static String replaceNickname(String text){
        if(!active()||!FreeVisualsClient.CONFIG.enabled("streamerNickname"))return text;
        long now=System.nanoTime();if(now-refreshed>500_000_000L||names==null){var set=new java.util.HashSet<String>();set.add(realNickname());var c=Minecraft.getInstance();if(c.getConnection()!=null)for(var info:c.getConnection().getOnlinePlayers())set.add(info.getProfile().name());set.remove("");names=Pattern.compile("(?<![A-Za-z0-9_])(?:"+set.stream().map(Pattern::quote).collect(java.util.stream.Collectors.joining("|"))+")(?![A-Za-z0-9_])",Pattern.CASE_INSENSITIVE);refreshed=now;}
        String alias=nickname(),shielded=text.replace(alias,"\u0000");return names.matcher(shielded).replaceAll(java.util.regex.Matcher.quoteReplacement(alias)).replace("\u0000",alias);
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
        if(!active()||!FreeVisualsClient.CONFIG.enabled("streamerNickname"))return original;
        return Component.literal(nickname());
    }
    private StreamerMode(){}
}
