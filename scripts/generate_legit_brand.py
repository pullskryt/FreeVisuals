"""Rasterize the project's own line-based wings with a diagonal edition mark."""
from pathlib import Path
from PIL import Image, ImageDraw
import json
root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/freevisuals'
def wings(draw,x,y,scale,color,stroke):
    for side in (-1,1):
        for i in range(3):
            start=x+(14+side*(1+i*.5))*scale;end=x+(14+side*(13-i*2.6))*scale
            top=y+(1+i*4)*scale;bottom=y+(15-i*1.1)*scale
            draw.line((start,bottom,end,top),fill=color,width=stroke)
            draw.line((end,top,end-side*3*scale,top+6*scale),fill=color,width=stroke)
    draw.line((x+2*scale,y+17*scale,x+26*scale,y-scale),fill=color,width=max(2,round(stroke*1.65)))
# 4x oversampling keeps the slash clear when Minecraft downsamples the badge.
im=Image.new('RGBA',(112,80));wings(ImageDraw.Draw(im),0,4,4,'white',5)
(root/'textures/font').mkdir(parents=True,exist_ok=True);im.save(root/'textures/font/wings_legit.png')
p=root/'font/wings.json';data=json.loads(p.read_text());data['providers']=[x for x in data['providers'] if x.get('file')!='freevisuals:font/wings_legit.png'];data['providers'].append({'type':'bitmap','file':'freevisuals:font/wings_legit.png','ascent':7,'height':10,'chars':['\ue701']});p.write_text(json.dumps(data,ensure_ascii=False)+'\n')
im=Image.new('RGBA',(1024,1024),(19,13,28,255));d=ImageDraw.Draw(im);d.rounded_rectangle((36,36,988,988),radius=210,fill=(46,28,70),outline=(138,91,196),width=9);wings(d,92,248,30,(206,173,255),35);im.resize((256,256),Image.Resampling.LANCZOS).save(root/'icon_legit.png')
print('LEGIT_BRAND_OK')
