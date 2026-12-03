package dev.freevisuals.client.config;
import dev.freevisuals.client.Edition;
import dev.freevisuals.client.Freecam;
public final class EditionSmoke {
 public static void main(String[] args)throws Exception{
  var s=Settings.detached();s.set("freecam",1);
  if(s.enabled("freecam")==Edition.LEGIT)throw new AssertionError("Settings contradict edition identity");
  boolean implementation=true;try{Freecam.class.getDeclaredField("realPosition");}catch(NoSuchFieldException expected){implementation=false;}
  if(implementation==Edition.LEGIT)throw new AssertionError("Freecam implementation contradicts edition");
  System.out.println("EDITION_SMOKE_OK "+(Edition.LEGIT?"LEGIT":"STANDARD")+" settings and camera implementation agree");
 }
}
