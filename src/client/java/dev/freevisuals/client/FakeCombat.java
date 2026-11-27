package dev.freevisuals.client;
/** Local training lifecycle. Lethal damage either pops a held totem or starts a recoverable death. */
public final class FakeCombat {
 public record Result(float health,float absorption,boolean totem,boolean death){}
 public static Result damage(float health,float absorption,float damage,boolean totem){if(health<=0||damage<=0)return new Result(health,absorption,false,false);float shield=Math.max(0,absorption-damage),remaining=Math.max(0,damage-absorption);if(remaining>=health)return totem?new Result(1,8,true,false):new Result(0,0,false,true);return new Result(health-remaining,shield,false,false);}
 private FakeCombat(){}
}
