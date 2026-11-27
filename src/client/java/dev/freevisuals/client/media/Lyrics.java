package dev.freevisuals.client.media;

import java.util.*;
import java.util.regex.*;

/** LRC timestamps, including multiple timestamps per line and global offset. */
public record Lyrics(List<Line> lines) {
    public record Line(long milliseconds,String text) {}
    public static final Lyrics EMPTY=new Lyrics(List.of());
    private static final Pattern STAMP=Pattern.compile("\\[(\\d{1,3}):([0-5]\\d)(?:[.:](\\d{1,3}))?]");
    private static final Pattern OFFSET=Pattern.compile("\\[offset:([+-]?\\d+)]",Pattern.CASE_INSENSITIVE);
    public Lyrics { lines=List.copyOf(lines); }
    public static Lyrics parse(String lrc){
        if(lrc==null||lrc.isBlank())return EMPTY;
        long offset=0;Matcher off=OFFSET.matcher(lrc);while(off.find())try{offset=Long.parseLong(off.group(1));}catch(NumberFormatException ignored){}
        List<Line> out=new ArrayList<>();
        for(String raw:lrc.split("\\R")){
            Matcher m=STAMP.matcher(raw);List<Long> times=new ArrayList<>();int end=0;
            while(m.find()){String frac=m.group(3);long fraction=frac==null?0:Long.parseLong((frac+"000").substring(0,3));times.add(Long.parseLong(m.group(1))*60_000+Long.parseLong(m.group(2))*1000+fraction);end=m.end();}
            String text=raw.substring(end).strip();
            for(long time:times)out.add(new Line(Math.max(0,time+offset),text));
        }
        out.sort(Comparator.comparingLong(Line::milliseconds));
        // At equal timestamps the last line wins, without a zero-length animation.
        List<Line> unique=new ArrayList<>();for(Line line:out){if(!unique.isEmpty()&&unique.getLast().milliseconds==line.milliseconds)unique.removeLast();unique.add(line);}
        return new Lyrics(unique);
    }
    public int indexAt(long position){int lo=0,hi=lines.size()-1,result=-1;while(lo<=hi){int mid=(lo+hi)>>>1;if(lines.get(mid).milliseconds<=position){result=mid;lo=mid+1;}else hi=mid-1;}return result;}
    public String text(int index){return index>=0&&index<lines.size()?lines.get(index).text:"";}
}
