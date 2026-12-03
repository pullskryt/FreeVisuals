"""Check compiled edition constants and implementations before uploading any release assets."""
import io,json,struct,zipfile
from pathlib import Path

def constant(data,field):
    stream=io.BytesIO(data)
    def u1():return struct.unpack('>B',stream.read(1))[0]
    def u2():return struct.unpack('>H',stream.read(2))[0]
    def u4():return struct.unpack('>I',stream.read(4))[0]
    if u4()!=0xCAFEBABE:raise ValueError('Not a Java class')
    u2();u2();pool=[None]*u2();i=1
    while i<len(pool):
        tag=u1()
        if tag==1:pool[i]=stream.read(u2()).decode('utf-8',errors='replace')
        elif tag==3:pool[i]=u4()
        elif tag==4:stream.read(4)
        elif tag in (5,6):stream.read(8);i+=1
        elif tag in (7,8,16,19,20):stream.read(2)
        elif tag in (9,10,11,12,17,18):stream.read(4)
        elif tag==15:stream.read(3)
        else:raise ValueError('Unexpected constant tag '+str(tag))
        i+=1
    u2();u2();u2()
    for _ in range(u2()):u2()
    for _ in range(u2()):
        u2();name=pool[u2()];u2()
        for _ in range(u2()):
            attribute=pool[u2()];length=u4();payload=stream.read(length)
            if name==field and attribute=='ConstantValue':return pool[struct.unpack('>H',payload)[0]]
    raise ValueError('Missing edition constant')

def verify(jar,legit):
    with zipfile.ZipFile(jar) as z:
        m=json.loads(z.read('fabric.mod.json'))
        assert constant(z.read('dev/freevisuals/client/Edition.class'),'LEGIT')==int(legit),'Compiled edition differs from requested archive'
        assert ('Legit' in m['name'])==legit,'Mod-list identity differs from edition'
        assert m['version'].endswith('-legit')==legit,'Version identity differs from edition'
        camera=z.read('dev/freevisuals/client/Freecam.class')
        assert (b'realPosition' in camera)!=legit,'Camera implementation differs from edition'
        mixins=json.loads(z.read('freevisuals.client.mixins.json'))['client']
        assert ('CameraMixin' in mixins)!=legit,'Camera mixin differs from edition'
    print('EDITION_VERIFIED',Path(jar).name if isinstance(jar,(str,Path)) else '<bundled JAR>','LEGIT' if legit else 'STANDARD')

def verify_bundle(bundle,legit):
    with zipfile.ZipFile(bundle) as z:
        names=[n for n in z.namelist() if n.startswith('mods/freevisuals-') and n.endswith('.jar')]
        assert len(names)==1,'A bundle must contain exactly one FreeVisuals JAR'
        assert names[0].endswith('-legit.jar' if legit else '-standard.jar'),'JAR filename differs from bundle edition'
        verify(io.BytesIO(z.read(names[0])),legit)
    print('BUNDLE_EDITION_VERIFIED',Path(bundle).name)
