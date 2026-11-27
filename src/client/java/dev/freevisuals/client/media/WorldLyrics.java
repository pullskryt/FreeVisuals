package dev.freevisuals.client.media;

/** Timed caption transitions use a monotonic clock, including when playback is paused. */
public final class WorldLyrics {
    public record Caption(String track,int index,String text,String next){
        public static final Caption EMPTY=new Caption("",-1,"","");
    }
    public record Frame(String current,String outgoing,String next,float progress){
        public boolean visible(){return !current.isBlank()||!outgoing.isBlank();}
    }
    private Caption current=Caption.EMPTY;
    private String outgoing="";
    private long changedAt;
    public static Caption select(MusicService.Snapshot snapshot,long now){
        if(snapshot==null||!snapshot.present()||!snapshot.hasPosition()||snapshot.lyrics().lines().isEmpty())return Caption.EMPTY;
        int index=snapshot.lyrics().indexAt(snapshot.positionAt(now));
        return new Caption(snapshot.key(),index,clean(snapshot.lyrics().text(index)),clean(snapshot.lyrics().text(index+1)));
    }
    private static String clean(String text){String value=text.replaceAll("[\\p{Cntrl}§]", " ").replaceAll("\\s+"," ").strip();int count=value.codePointCount(0,value.length());return count>240?value.substring(0,value.offsetByCodePoints(0,239))+"…":value;}
    public Frame sample(MusicService.Snapshot snapshot,long now){
        Caption selected=select(snapshot,now);
        if(!selected.equals(current)){
            // A track change or unavailable player must never leave another song's caption in the world.
            outgoing=selected.track().equals(current.track())?current.text():"";
            current=selected;changedAt=now;
        }
        float t=Math.clamp((now-changedAt)/300_000_000f,0,1),ease=t*t*(3-2*t);
        if(t>=1)outgoing="";
        return new Frame(current.text(),outgoing,current.next(),ease);
    }
    public void reset(){current=Caption.EMPTY;outgoing="";changedAt=0;}
}
