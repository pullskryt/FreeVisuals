package dev.freevisuals.client.ui;
/** One request per death screen; vanilla's ready state and hardcore rules always take priority. */
public final class RespawnCountdown {
 private int ticks;private boolean sent;
 public void reset(){ticks=0;sent=false;}public int ticks(){return ticks;}
 public boolean tick(boolean enabled,boolean hardcore,boolean ready,double milliseconds){ticks++;if(sent||!enabled||hardcore||!ready||ticks*50<Math.max(1000,milliseconds))return false;sent=true;return true;}
}
