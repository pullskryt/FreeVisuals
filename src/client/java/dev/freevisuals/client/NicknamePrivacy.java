package dev.freevisuals.client;

import net.minecraft.network.chat.*;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;
import java.util.regex.*;

/** Replaces only the local account name while keeping prefix/suffix styles and interactions. */
public final class NicknamePrivacy {
    private record Run(String text,Style style){}
    private record Match(int start,int end){}
    private static String cachedName="";private static Pattern cachedPattern;
    private static synchronized Pattern pattern(String own){if(!own.equals(cachedName)||cachedPattern==null){cachedName=own;cachedPattern=Pattern.compile("(?<![A-Za-z0-9_])"+Pattern.quote(own)+"(?![A-Za-z0-9_])",Pattern.CASE_INSENSITIVE);}return cachedPattern;}
    private static List<Match> matches(String text,String own,String alias){
        if(own==null||own.isBlank()||alias.equals(own))return List.of();var matcher=pattern(own).matcher(text);List<Match> result=new ArrayList<>();
        while(matcher.find()){boolean shielded=false;if(!alias.isEmpty())for(int at=text.indexOf(alias);at>=0&&at<=matcher.start();at=text.indexOf(alias,at+Math.max(1,alias.length())))if(matcher.end()<=at+alias.length()){shielded=true;break;}if(!shielded)result.add(new Match(matcher.start(),matcher.end()));}return result;
    }
    public static String replace(String text,String own,String alias){var found=matches(text,own,alias);if(found.isEmpty())return text;StringBuilder out=new StringBuilder();int from=0;for(var match:found){out.append(text,from,match.start).append(alias);from=match.end;}return out.append(text,from,text.length()).toString();}
    private static List<Run> replaced(List<Run> runs,String own,String alias){
        StringBuilder text=new StringBuilder();for(var run:runs)text.append(run.text);var found=matches(text.toString(),own,alias);if(found.isEmpty())return null;
        List<Run> out=new ArrayList<>();int from=0;for(var match:found){appendRange(out,runs,from,match.start);Style style=Style.EMPTY;int position=0;for(var run:runs){if(match.start<position+run.text.length()){style=run.style;break;}position+=run.text.length();}out.add(new Run(alias,style));from=match.end;}appendRange(out,runs,from,text.length());return out;
    }
    private static void appendRange(List<Run> out,List<Run> runs,int from,int to){int at=0;for(var run:runs){int end=at+run.text.length(),a=Math.max(from,at),b=Math.min(to,end);if(a<b)out.add(new Run(run.text.substring(a-at,b-at),run.style));at=end;if(at>=to)break;}}
    public static Component replace(Component component,String own,String alias){
        List<Run> runs=new ArrayList<>();component.visit((style,text)->{runs.add(new Run(text,style));return Optional.empty();},Style.EMPTY);
        var changed=replaced(runs,own,alias);if(changed==null)return component;var result=Component.empty();for(var run:changed)result.append(Component.literal(run.text).withStyle(run.style));return result;
    }
    public static FormattedCharSequence replace(FormattedCharSequence sequence,String own,String alias){
        StringBuilder plain=new StringBuilder();sequence.accept((index,style,cp)->{plain.appendCodePoint(cp);return true;});if(matches(plain.toString(),own,alias).isEmpty())return sequence;
        List<Run> runs=new ArrayList<>();sequence.accept((index,style,cp)->{runs.add(new Run(new String(Character.toChars(cp)),style));return true;});var changed=replaced(runs,own,alias);if(changed==null)return sequence;
        return sink->{int index=0;for(var run:changed)for(int offset=0;offset<run.text.length();){int cp=run.text.codePointAt(offset);if(!sink.accept(index,run.style,cp))return false;int count=Character.charCount(cp);offset+=count;index+=count;}return true;};
    }
    private NicknamePrivacy(){}
}
