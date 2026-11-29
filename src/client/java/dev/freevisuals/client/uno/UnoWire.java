package dev.freevisuals.client.uno;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Compact recipient-bound snapshots. Other room members cannot read a player's hand. */
public final class UnoWire {
    private static final SecureRandom RANDOM=new SecureRandom();
    public record Snapshot(int round,int revision,int self,int top,int color,int turn,int winner,int direction,List<Integer> counts,List<Integer> hand) {
        public Snapshot(int round,int revision,int self,int top,int color,int turn,int winner,int direction,List<Integer> counts,List<Integer> hand){this.round=round;this.revision=revision;this.self=self;this.top=top;this.color=color;this.turn=turn;this.winner=winner;this.direction=direction;this.counts=List.copyOf(counts);this.hand=List.copyOf(hand);validate(this);}
        private static void validate(Snapshot s){int n=s.counts.size();if(s.round<1||s.revision<0||n<2||n>4||s.self<0||s.self>=n||s.top<0||s.top>53||s.color<0||s.color>3||s.turn<0||s.turn>=n||s.winner< -1||s.winner>=n||Math.abs(s.direction)!=1||s.hand.size()>108||s.counts.get(s.self)!=s.hand.size()||s.counts.stream().anyMatch(c->c<0||c>108)||s.counts.stream().mapToInt(Integer::intValue).sum()>107||s.hand.stream().anyMatch(c->c<0||c>53))throw new IllegalArgumentException("Invalid UNO snapshot");}
    }
    public static KeyPair keyPair(){try{return KeyPairGenerator.getInstance("X25519").generateKeyPair();}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}
    public static String publicKey(KeyPair pair){return Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());}
    public static SecretKey derive(KeyPair pair,String publicKey)throws GeneralSecurityException {byte[] encoded=Base64.getDecoder().decode(publicKey);if(encoded.length!=44)throw new GeneralSecurityException("Invalid X25519 key");var peer=KeyFactory.getInstance("X25519").generatePublic(new X509EncodedKeySpec(encoded));var agreement=KeyAgreement.getInstance("X25519");agreement.init(pair.getPrivate());agreement.doPhase(peer,true);return new SecretKeySpec(Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(agreement.generateSecret()),16),"AES");}
    public static String compact(UUID id){var bytes=ByteBuffer.allocate(16).putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array();return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
    public static UUID uuid(String text){if(text.length()!=22)throw new IllegalArgumentException("Invalid id");var b=ByteBuffer.wrap(Base64.getUrlDecoder().decode(text));return new UUID(b.getLong(),b.getLong());}
    private static byte[] aad(String game,int round,int revision,UUID recipient){return (game+"|"+round+"|"+revision+"|"+compact(recipient)).getBytes(StandardCharsets.UTF_8);}
    public static String seal(SecretKey key,String game,UUID recipient,Snapshot state)throws GeneralSecurityException {
        byte[] iv=new byte[12];RANDOM.nextBytes(iv);var b=ByteBuffer.allocate(9+state.counts.size()+state.hand.size());b.put((byte)1).put((byte)state.self).put((byte)state.top).put((byte)state.color).put((byte)state.turn).put((byte)(state.winner+1)).put((byte)state.direction).put((byte)state.counts.size());for(int n:state.counts)b.put((byte)n);b.put((byte)state.hand.size());for(int card:state.hand)b.put((byte)card);
        var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key,new GCMParameterSpec(128,iv));cipher.updateAAD(aad(game,state.round,state.revision,recipient));byte[] encrypted=cipher.doFinal(b.array());byte[] result=Arrays.copyOf(iv,iv.length+encrypted.length);System.arraycopy(encrypted,0,result,iv.length,encrypted.length);return Base64.getEncoder().encodeToString(result);
    }
    public static Snapshot open(SecretKey key,String game,UUID recipient,int round,int revision,String text)throws GeneralSecurityException {
        byte[] bytes=Base64.getDecoder().decode(text);if(bytes.length<37||bytes.length>160)throw new GeneralSecurityException("Invalid state size");var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Arrays.copyOf(bytes,12)));cipher.updateAAD(aad(game,round,revision,recipient));var b=ByteBuffer.wrap(cipher.doFinal(Arrays.copyOfRange(bytes,12,bytes.length)));if(b.get()!=1)throw new GeneralSecurityException("Unknown state version");int self=b.get()&255,top=b.get()&255,color=b.get()&255,turn=b.get()&255,winner=(b.get()&255)-1,direction=b.get(),n=b.get()&255;if(n<2||n>4||b.remaining()<n+1)throw new GeneralSecurityException("Invalid seats");var counts=new ArrayList<Integer>();for(int i=0;i<n;i++)counts.add(b.get()&255);int length=b.get()&255;if(length!=b.remaining())throw new GeneralSecurityException("Invalid hand length");var hand=new ArrayList<Integer>();while(b.hasRemaining())hand.add(b.get()&255);return new Snapshot(round,revision,self,top,color,turn,winner,direction,counts,hand);
    }
    private UnoWire(){}
}
