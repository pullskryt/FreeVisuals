package dev.freevisuals.client.media;

import dev.freevisuals.client.render.ZoomAnimation;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.ByteArrayOutputStream;
import java.util.Base64;

public final class MediaSmoke {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        ZoomAnimation z=new ZoomAnimation();long now=1_000_000_000L;
        check(z.sample(false,3,200,now)==1,"Zoom starts at native FOV");
        check(z.sample(true,3,200,now)==1,"Zoom must not jump on press");
        double half=z.sample(true,3,200,now+100_000_000L);check(Math.abs(half-Math.sqrt(3))<.0001,"Zoom midpoint");
        check(Math.abs(z.sample(true,3,200,now+200_000_000L)-3)<.0001,"Zoom reaches factor");
        double before=z.sample(false,3,200,now+210_000_000L);check(Math.abs(before-3)<.0001,"Release must not snap");
        check(z.sample(false,3,200,now+410_000_000L)==1,"Zoom returns to native FOV");
        z.reset();z.sample(true,4,200,now);double mid=z.sample(true,4,200,now+70_000_000);check(z.sample(false,4,200,now+70_000_000)==mid,"Mid-animation reversal jumps");
        check(z.sample(false,4,200,now+270_000_000)==1,"Reversal completion");
        check(Math.abs(z.sample(true,5,0,now+300_000_000)-5)<.000001,"Instant zoom option");
        for(int fps:new int[]{30,60,144,524}){z.reset();z.sample(true,3,220,now);for(long t=0;t<220_000_000;t+=1_000_000_000L/fps)z.sample(true,3,220,now+t);check(Math.abs(z.sample(true,3,220,now+220_000_000)-3)<.00001,"Frame-dependent duration");}
        Lyrics l=Lyrics.parse("[ar:artist]\n[offset:-200]\n[00:01.20][00:03.456]First line\n[00:02.5]Second\n[00:04.00]\n[00:05]Last\n[00:05]Replacement");
        check(l.lines().size()==5,"Repeated timestamps/empty lines");check(l.lines().getFirst().milliseconds()==1000,"Offset/fraction conversion");
        check(l.indexAt(999)==-1&&l.indexAt(1000)==0,"Timestamp boundaries");check(l.text(l.indexAt(2300)).equals("Second"),"Second line");
        check(l.text(l.indexAt(3300)).equals("First line"),"Multiple timestamp line");check(l.text(l.indexAt(3900)).isEmpty(),"Instrumental gap");
        check(l.text(l.indexAt(4900)).equals("Replacement"),"Duplicate timestamp choice");check(l.indexAt(1200)==0,"Backward seek");
        check(Lyrics.parse("plain text").lines().isEmpty(),"Do not invent timestamps for plain text");
        var track=new MusicService.Snapshot("key","title","artist","app",4000,6000,true,true,now,null,l,"");
        check(track.positionAt(now+500_000_000)==4500,"Playback interpolation");check(track.positionAt(now+9_000_000_000L)==6000,"Duration clamp");
        var paused=new MusicService.Snapshot("key","title","artist","app",4000,6000,true,false,now,null,l,"");check(paused.positionAt(now+9_000_000_000L)==4000,"Paused track drifts");
        check(!MusicService.localFileName("artist/../../", "bad:title?").contains("/"),"Local LRC escapes directory");
        BufferedImage image=new BufferedImage(400,200,BufferedImage.TYPE_INT_ARGB);for(int y=0;y<200;y++)for(int x=0;x<400;x++)image.setRGB(x,y,y<100?0xffff0000:0xff0000ff);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();ImageIO.write(image,"png",bytes);
        var cover=MusicService.decodeCover("test","data:image/png;base64,"+Base64.getEncoder().encodeToString(bytes.toByteArray()));
        check(cover.width()==200&&cover.height()==200,"Cover square crop");check(cover.argb()[0]==0xffff0000&&cover.argb()[39999]==0xff0000ff,"Cover orientation");
        check(MusicService.decodeCover("none","")==null,"Missing cover");
        System.out.println("P1_MEDIA_SMOKE_OK assertions="+checks);
    }
}
