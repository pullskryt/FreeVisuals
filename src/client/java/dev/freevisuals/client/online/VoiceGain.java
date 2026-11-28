package dev.freevisuals.client.online;
/** Linear gain for quiet speech, smooth limiting for peaks; never wraps 16-bit PCM. */
public final class VoiceGain {
 public static int scale(int sample,int percent){return Math.round(sample*Math.clamp(percent,0,1000)/100f);}
 public static short limit(int sample){double magnitude=Math.abs((double)sample);if(magnitude<=28000)return (short)sample;double softened=28000+4767*(1-Math.exp(-(magnitude-28000)/4767));return (short)Math.copySign(Math.min(32767,softened),sample);}
 private VoiceGain(){}
}
