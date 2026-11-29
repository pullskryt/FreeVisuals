"""Create a separately compiled Legit source tree. Never modifies the normal edition."""
import argparse, json, shutil, subprocess
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]

def body(text,signature,replacement):
    start=text.index(signature); opening=text.index('{',start); level=1; pos=opening+1; quote=None; escape=False
    while level:
        ch=text[pos]
        if quote:
            if escape: escape=False
            elif ch=='\\': escape=True
            elif ch==quote: quote=None
        elif ch in ('"',"'"):quote=ch
        elif ch=='{':level+=1
        elif ch=='}':level-=1
        pos+=1
    return text[:opening+1]+replacement+text[pos-1:]

def prepare(destination):
    destination=destination.resolve()
    if destination!=ROOT/'build/legit-project':raise ValueError('Use build/legit-project for the generated source tree')
    if destination.exists():shutil.rmtree(destination)
    files=set(subprocess.check_output(['git','ls-files','-co','--exclude-standard','-z'],cwd=ROOT).decode().split('\0'))-{''}
    for name in files:
        source=ROOT/name
        if source.is_file():
            target=destination/name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(source,target)
    java=destination/'src/client/java/dev/freevisuals/client'
    edition=java/'Edition.java';edition.write_text(edition.read_text().replace('LEGIT = false','LEGIT = true'))
    props=destination/'gradle.properties';props.write_text(props.read_text().replace('mod_version=0.7.0-beta-pre.4','mod_version=0.7.0-beta-pre.4-legit'))
    # Compatibility shells preserve shared UI linkage; the camera/action implementations are absent.
    (java/'Freecam.java').write_text('''package dev.freevisuals.client;
public final class Freecam {
 public static boolean active(){return false;} public static void stop(){} public static void turn(double x,double y){}
 public static void tick(net.minecraft.client.Minecraft c){} public static float yaw(){return 0;} public static float pitch(){return 0;}
 public static net.minecraft.world.phys.Vec3 position(float p){return net.minecraft.world.phys.Vec3.ZERO;}
}''')
    (java/'Freelook.java').write_text('''package dev.freevisuals.client;
public final class Freelook {
 public static boolean active(){return false;} public static void stop(net.minecraft.client.Minecraft c){} public static void turn(double x,double y){}
 public static void update(net.minecraft.client.Minecraft c){} public static void perspectiveChanged(){}
 public static float yaw(){return 0;} public static float pitch(){return 0;}
 public static net.minecraft.client.CameraType perspective(net.minecraft.client.CameraType saved){return saved;}
}''')
    (java/'PearlBind.java').write_text('''package dev.freevisuals.client;
public final class PearlBind {
 public static void tick(net.minecraft.client.Minecraft c){} public static boolean use(net.minecraft.client.Minecraft c){return false;}
 public static boolean mouse(int b,int a){return false;} public static boolean scroll(double d){return false;}
}''')
    patches={
      'ChatMacros.java': [('public static void tick(',''),('public static List<dev.freevisuals.client.config.ChatBind> collect(','return List.of();')],
      'AuctionWatch.java':[('public static void tick(','')],
      'FakePlayers.java':[('public static void spawn(',''),('public static void tick(',''),('public static void hit(','')],
      'render/TargetEsp.java':[('public static boolean prepare(','return false;'),('public static void render(','')],
      'render/TargetHud.java':[('public static AbstractClientPlayer pick(','return null;'),('public static boolean available(','return false;'),('public static void renderGui(','')],
      'render/NearHud.java':[('public static void renderGui(','')],
      'render/Trajectories.java':[('public static boolean enabled(','return false;'),('public static void render(','')],
    }
    for name,methods in patches.items():
        p=java/name;s=p.read_text()
        for signature,value in methods:s=body(s,signature,value)
        p.write_text(s)
    # Remove the automatic sprint action itself, plus its feature gates in the UI/config.
    p=java/'FreeVisualsClient.java';s=p.read_text();s='\n'.join(line for line in s.split('\n') if 'c.player.setSprinting(true)' not in line)
    s=s.replace('FREELOOK=KeyBindingHelper.registerKeyBinding(', 'if(!Edition.LEGIT)FREELOOK=KeyBindingHelper.registerKeyBinding(');p.write_text(s)
    remove={'FreecamInputMixin','FreecamInteractionMixin','CameraMixin','FreelookPerspectiveMixin','LightTextureMixin','DebugEntriesMixin','FireOverlayMixin'}
    p=destination/'src/main/resources/freevisuals.client.mixins.json';data=json.loads(p.read_text());data['client']=[name for name in data['client'] if name not in remove];p.write_text(json.dumps(data,indent=2)+'\n')
    for name in remove:(java/'mixin'/f'{name}.java').unlink(missing_ok=True)
    # Dedicated mod-list identity and vector-rasterized crossed-wings app icon.
    p=destination/'src/main/resources/fabric.mod.json';data=json.loads(p.read_text());data['name']='FreeVisuals Legit';data['description']='Conservative cosmetic edition. No Freecam, macros, action automation or player radar. Server approval is separate.';data['icon']='assets/freevisuals/icon_legit.png';p.write_text(json.dumps(data,indent=2)+'\n')
    print('LEGIT_SOURCE_OK',destination)

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--destination',type=Path,default=ROOT/'build/legit-project');args=parser.parse_args();prepare(args.destination)
