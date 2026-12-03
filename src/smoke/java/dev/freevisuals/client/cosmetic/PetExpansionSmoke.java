package dev.freevisuals.client.cosmetic;
import dev.freevisuals.client.config.*;
import java.util.*;
public final class PetExpansionSmoke {
 private static int checks;
 private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
 public static void verify(){
  check(Catalog.find("petType").choices().size()==6,"Pet choices missing");var signatures=new HashSet<Integer>();
  for(int type=0;type<6;type++){
   var s=Settings.detached();s.set("petType",type);var restored=Settings.detached();restored.apply(ConfigKey.decode(ConfigKey.encode(s)));check(restored.integer("petType")==type,"Pet index clamped on preset import");
   signatures.add(Arrays.hashCode(PetModels.make(type,0xC2B0E6,0xD5ACFF,0).body().data()));
   for(int color:new int[]{0,0xFFFFFF,0xC2B0E6})for(int expression=0;expression<5;expression++){
    var m=PetModels.make(type,color,0xAD88EB,expression);check(m.body().vertices()>0&&m.face().vertices()>0,"Pet geometry empty");
    for(var part:List.of(m.body(),m.face(),m.ears(),m.tail())){check(part.vertices()<65532&&part.vertices()%3==0,"Pet mesh truncated");var values=part.data();for(int i=0;i<values.length;i++){check(Float.isFinite(values[i]),"Non-finite model value");if(i%9==8)check(values[i]==1,"Transparent pet geometry");}}
    if(type==3||type==5)check(m.ears().vertices()>0&&m.tail().vertices()>0,"Animated parts missing");
   }
  }
  check(signatures.size()==6,"New pets reuse an existing model");check(PetModels.collisionHeight(3)>.9f,"Rabbit ears exceed collision clearance");
  System.out.println("PET_EXPANSION_OK checks="+checks+"; six distinct pets; preset IDs; all colors/expressions; opaque bounded geometry; rabbit clearance");
 }
 public static void main(String[] args){verify();}
}
