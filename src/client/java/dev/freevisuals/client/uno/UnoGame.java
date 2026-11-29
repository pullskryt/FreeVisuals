package dev.freevisuals.client.uno;
import java.util.*;

/** Standard 108-card deck. House rule: drawing ends the turn; no stacking or UNO penalty. */
public final class UnoGame {
 private final Random random;private final List<Integer> deck=new ArrayList<>(),discard=new ArrayList<>();private final List<List<Integer>> hands=new ArrayList<>();
 private int turn,direction=1,color,winner=-1,revision;
 public UnoGame(int players,Random random){if(players<2||players>4)throw new IllegalArgumentException("2–4 players");this.random=random;
  for(int c=0;c<4;c++)for(int rank=0;rank<13;rank++){deck.add(c*13+rank);if(rank!=0)deck.add(c*13+rank);}for(int i=0;i<4;i++){deck.add(52);deck.add(53);}Collections.shuffle(deck,random);
  for(int i=0;i<players;i++){hands.add(new ArrayList<>());take(i,7);}int first;do{first=deck.removeLast();deck.addFirst(first);}while(first>=52||first%13>=10);deck.removeFirst();discard.add(first);color=first/13;
 }
 public List<Integer> hand(int player){return List.copyOf(hands.get(player));}public int players(){return hands.size();}public int turn(){return turn;}public int color(){return color;}public int top(){return discard.getLast();}public int winner(){return winner;}public int revision(){return revision;}public int direction(){return direction;}
 public boolean legal(int player,int card){return winner<0&&turn==player&&hands.get(player).contains(card)&&(card>=52||card/13==color||top()<52&&card%13==top()%13)&&(card!=53||hands.get(player).stream().noneMatch(c->c<52&&c/13==color));}
 public boolean play(int player,int card,int chosenColor){if(!legal(player,card)||chosenColor<0||chosenColor>3)return false;hands.get(player).remove(Integer.valueOf(card));discard.add(card);color=card>=52?chosenColor:card/13;int rank=card<52?card%13:-1;
  if(rank==11)direction=-direction;int next=next(player);if(rank==12||card==53){take(next,card==53?4:2);next=next(next);}else if(rank==10||rank==11&&hands.size()==2)next=next(next);
  if(hands.get(player).isEmpty())winner=player;turn=next;revision++;return true;
 }
 public boolean draw(int player){if(winner>=0||turn!=player)return false;take(player,1);turn=next(player);revision++;return true;}
 private int next(int player){return Math.floorMod(player+direction,hands.size());}
 private void take(int player,int n){for(int i=0;i<n;i++){if(deck.isEmpty()&&discard.size()>1){int top=discard.removeLast();deck.addAll(discard);discard.clear();discard.add(top);Collections.shuffle(deck,random);}if(deck.isEmpty())break;hands.get(player).add(deck.removeLast());}}
 public int bestColor(int player){int[] counts=new int[4];for(int card:hands.get(player))if(card<52)counts[card/13]++;int best=0;for(int i=1;i<4;i++)if(counts[i]>counts[best])best=i;return best;}
 public void bot(){int player=turn;for(int card:hand(player))if(legal(player,card)){play(player,card,bestColor(player));return;}draw(player);}
 public int totalCards(){return deck.size()+discard.size()+hands.stream().mapToInt(List::size).sum();}
 public static String label(int card){if(card==52)return "WILD";if(card==53)return "+4";return switch(card%13){case 10->"SKIP";case 11->"REV";case 12->"+2";default->String.valueOf(card%13);};}
 public static String colorName(int color){return new String[]{"Красный","Жёлтый","Зелёный","Синий"}[Math.clamp(color,0,3)];}
 public static int rgb(int color){return new int[]{0xFFE45565,0xFFECCF55,0xFF51BD86,0xFF5495E8}[Math.clamp(color,0,3)];}
}
