"""Package the separately compiled Legit edition with Fabric API only."""
import argparse,hashlib,io,json,shutil,zipfile
from pathlib import Path
from verify_edition import verify,verify_bundle
root=Path(__file__).resolve().parents[1]
p=argparse.ArgumentParser();p.add_argument('--previous-bundle',type=Path,required=True);p.add_argument('--output',type=Path,required=True);a=p.parse_args()
src=root/'build/legit-project';out=a.output.resolve();out.mkdir(parents=True,exist_ok=True)
version='0.7.0-beta-pre.4-legit';jar=src/f'build/libs/freevisuals-{version}.jar'
verify(jar,True)
with zipfile.ZipFile(jar) as z:
 assert json.loads(z.read('fabric.mod.json'))['name']=='FreeVisuals Legit'
 assert json.loads(z.read('fabric.mod.json'))['version']==version
 assert len(z.read('dev/freevisuals/client/Freecam.class'))<2000
 for forbidden in (b'realPosition',b'glfw',b'setSprinting'):
  assert forbidden not in z.read('dev/freevisuals/client/Freecam.class')
 assert b'ServerboundSetCarriedItemPacket' not in z.read('dev/freevisuals/client/PearlBind.class')
 assert 'assets/freevisuals/icon_legit.png' in z.namelist()
 mixins=json.loads(z.read('freevisuals.client.mixins.json'))['client']
 assert not set(mixins)&{'CameraMixin','FreecamInputMixin','FreecamInteractionMixin','FireOverlayMixin'}
if hashlib.sha256(a.previous_bundle.read_bytes()).hexdigest()!='dc2858a7ea1d25656bbe53da2ed34dd0373731b80c672f124f66ac5667df1de2':raise ValueError('Companion checksum mismatch')
shutil.copy2(jar,out/jar.name)
bundle=out/f'FreeVisuals-{version}-Fabric-1.21.11.zip'
with zipfile.ZipFile(a.previous_bundle) as old,zipfile.ZipFile(bundle,'w',zipfile.ZIP_DEFLATED) as z:
 z.writestr('mods/fabric-api-0.141.6+1.21.11.jar',old.read('mods/fabric-api-0.141.6+1.21.11.jar'))
 z.write(jar,'mods/'+jar.name)
 z.writestr('README.txt',(root/'docs/legit.md').read_text())
verify_bundle(bundle,True)
source=out/f'FreeVisuals-{version}-source.zip'
with zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED) as z:
 for f in src.rglob('*'):
  relative=f.relative_to(src)
  if f.is_file() and not set(relative.parts)&{'build','.gradle','.git','run'}:z.write(f,'FreeVisuals-Legit/'+str(relative))
artifacts=[out/jar.name,bundle,source]
(out/f'FreeVisuals-{version}-SHA256SUMS.txt').write_text(''.join(hashlib.sha256(f.read_bytes()).hexdigest()+'  '+f.name+'\n' for f in artifacts))
print('LEGIT_PACKAGE_OK',', '.join(f.name for f in artifacts))
