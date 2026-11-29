"""Package an already-built local test JAR and the complete current source tree. Never publishes."""
import argparse, hashlib, json, re, shutil, subprocess, zipfile
from datetime import datetime, timezone
from pathlib import Path

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--output', type=Path, required=True)
args = parser.parse_args()
version = re.search(r'^mod_version=(.+)$', (root/'gradle.properties').read_text(), re.M)[1]
output = args.output.resolve()
output.mkdir(parents=True, exist_ok=True)
jar = root/'build/libs'/f'freevisuals-{version}.jar'
with zipfile.ZipFile(jar) as archive:
    assert json.loads(archive.read('fabric.mod.json'))['version'] == version
    for name in ('info', 'success', 'warning', 'error', 'invite', 'turn'):
        assert f'assets/freevisuals/sounds/notify_{name}.ogg' in archive.namelist()
    for name, recorded in {'info':'ui_tap','success':'ui_chime','warning':'ui_wood','error':'ui_snap','invite':'ui_coin','turn':'ui_key'}.items():
        assert archive.read(f'assets/freevisuals/sounds/notify_{name}.ogg') == archive.read(f'assets/freevisuals/sounds/{recorded}.ogg')
    for cls in ('notifications/Notifications', 'notifications/NotificationLayout', 'uno/UnoSession', 'input/FeatureBindings', 'input/CustomCursor', 'config/MediaSlot'):
        assert f'dev/freevisuals/client/{cls}.class' in archive.namelist()
shutil.copy2(jar, output/jar.name)
files = sorted(set(subprocess.check_output(['git','ls-files','-co','--exclude-standard','-z'], cwd=root).decode().split('\0')) - {''})
source = output/f'FreeVisuals-{version}-source.zip'
prefix = f'FreeVisuals-{version}/'
with zipfile.ZipFile(source,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as archive:
    manifest = {}
    for name in files:
        path = root/name
        if path.is_file():
            archive.write(path, prefix+name)
            manifest[name] = hashlib.sha256(path.read_bytes()).hexdigest()
    archive.writestr(prefix+'LOCAL_BUILD.json', json.dumps({'version':version,'published':False,'base_commit':subprocess.check_output(['git','rev-parse','HEAD'],cwd=root,text=True).strip(),'created_utc':datetime.now(timezone.utc).isoformat(),'sha256':manifest},ensure_ascii=False,indent=2)+'\n')
with zipfile.ZipFile(source) as archive:
    assert archive.testzip() is None
    assert prefix+'gradlew' in archive.namelist()
    assert prefix+'src/client/java/dev/freevisuals/client/notifications/Notifications.java' in archive.namelist()
notes = output/f'FreeVisuals-{version}-testing.md'
shutil.copy2(root/('docs/beta-pre'+version.rsplit('.',1)[-1]+'.md'), notes)
artifacts = [output/jar.name, source, notes]
(output/f'FreeVisuals-{version}-SHA256SUMS.txt').write_text(''.join(hashlib.sha256(p.read_bytes()).hexdigest()+'  '+p.name+'\n' for p in artifacts))
for path in artifacts:
    print(f'{path.name}: {path.stat().st_size:,} bytes')
print(f'LOCAL_PACKAGE_OK {len(manifest)} source files; JAR version and ZIP contents verified; no publishing')
