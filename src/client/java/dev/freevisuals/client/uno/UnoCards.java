package dev.freevisuals.client.uno;
import dev.freevisuals.client.render.GlassRenderer;
/** Native rounded cards with suit, number and action geometry, sharing the glass renderer. */
public final class UnoCards {
 public static void draw(GlassRenderer r,int card,float x,float y,float w,float h,boolean back,boolean active){int rgb=back||card>=52?0x252C37:UnoGame.rgb(card/13)&0xFFFFFF;int white=0xFFF5F4EC;r.solid(x+3,y+6,w,h,10,0x38000000);r.solid(x,y,w,h,10,active?0xFFF6F9FF:0xFFD1D7E0);r.solid(x+2,y+2,w-4,h-4,9,0xFF151C24);r.solid(x+6,y+6,w-12,h-12,7,0xFF000000|rgb);
  if(back){r.solid(x+w*.13f,y+h*.22f,w*.74f,h*.56f,w*.35f,0xFF263440);r.centeredText("UNO",x,y+h*.3f,w,h*.4f,w*.25f,white);r.line(x+12,y+12,x+w-12,y+12,1,0x4AFFFFFF);return;}
  r.solid(x+w*.12f,y+h*.22f,w*.76f,h*.56f,w*.36f,0xE9F5F1E8);String label=UnoGame.label(card);float size=label.length()==1?w*.57f:label.equals("+4")||label.equals("+2")?w*.39f:w*.2f;String corner=label.equals("SKIP")?"×":label.equals("REV")?"R":label.equals("WILD")?"W":label;r.text(corner,x+9,y+9,Math.max(9,w*.16f),white);r.text(corner,x+w-9-r.textWidth(corner,Math.max(9,w*.16f)),y+h-Math.max(9,w*.16f)-10,Math.max(9,w*.16f),white);
  if(card==52){float side=w*.18f;for(int i=0;i<4;i++)r.solid(x+w*.32f+(i%2)*side,y+h*.38f+(i/2)*side,side-1,side-1,3,UnoGame.rgb(i));}else if(card<52&&card%13==10){r.solid(x+w*.32f,y+h*.37f,w*.36f,w*.36f,w*.18f,0xFF000000|rgb,3);r.line(x+w*.35f,y+h*.37f+w*.3f,x+w*.65f,y+h*.37f+w*.04f,3,0xFF000000|rgb);}else r.centeredText(label,x+5,y+h*.26f,w-10,h*.45f,size,0xFF000000|rgb);
  r.solid(x+8,y+7,w-16,1,1,0x60FFFFFF);
 }
 private UnoCards(){}
}
