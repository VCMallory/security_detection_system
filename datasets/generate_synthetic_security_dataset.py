from __future__ import annotations
import json, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent
IMG = 128
CLASSES = ['knife','gun_part','explosive','lighter','flammable_liquid','blunt_weapon']
COUNTS = {'train':96,'val':18,'test':18}

class Obj:
    def __init__(self, cls, x, y, s, box_fn, draw_fn):
        self.cls=cls; self.x=x; self.y=y; self.s=s; self._box_fn=box_fn; self._draw_fn=draw_fn
        self.box=box_fn(x,y,s)
    def draw(self, d): self._draw_fn(d,self.x,self.y,self.s)
    def yolo(self):
        x1,y1,x2,y2=self.box
        cx=((x1+x2)/2)/IMG; cy=((y1+y2)/2)/IMG; w=(x2-x1)/IMG; h=(y2-y1)/IMG
        return f"{self.cls} {cx:.6f} {cy:.6f} {w:.6f} {h:.6f}"

def bg(d, rnd):
    c=rnd.randint(228,246); d.rectangle([0,0,IMG,IMG], fill=(c,c,c))
    for _ in range(15):
        x1,y1=rnd.randint(0,IMG), rnd.randint(0,IMG)
        x2,y2=x1+rnd.randint(-30,30), y1+rnd.randint(-30,30)
        cc=rnd.randint(215,235); d.line([x1,y1,x2,y2], fill=(cc,cc,cc), width=rnd.randint(1,2))

def knife_box(x,y,s):
    bw,bh=int(34*s),int(8*s); hw,hh=int(12*s),int(10*s)
    return (x,y-1,x+bw+hw,y+max(bh,hh))
def knife_draw(d,x,y,s):
    bw,bh=int(34*s),int(8*s); hw,hh=int(12*s),int(10*s)
    d.rounded_rectangle([x,y,x+bw,y+bh], radius=max(1,int(2*s)), fill=(210,220,230))
    d.rounded_rectangle([x+bw-1,y-1,x+bw+hw,y+hh], radius=max(1,int(2*s)), fill=(60,55,50))

def gun_box(x,y,s):
    w,h=int(28*s),int(14*s)
    return (x,y,x+w+int(7*s),y+int(24*s))
def gun_draw(d,x,y,s):
    w,h=int(28*s),int(14*s)
    d.rounded_rectangle([x,y,x+w,y+h], radius=max(1,int(2*s)), fill=(95,95,100))
    d.polygon([(x+int(14*s),y+h),(x+int(20*s),y+h),(x+int(16*s),y+int(24*s))], fill=(70,70,75))
    d.rectangle([x+w-int(4*s), y+int(5*s), x+w+int(7*s), y+int(8*s)], fill=(120,120,126))

def explosive_box(x,y,s):
    sw,sh=int(8*s),int(26*s); gap=int(2*s)
    return (x,y-int(10*s),x+3*sw+2*gap,y+sh)
def explosive_draw(d,x,y,s):
    sw,sh=int(8*s),int(26*s); gap=int(2*s)
    cols=[(200,40,35),(220,55,45),(190,35,30)]
    for i in range(3):
        xx=x+i*(sw+gap); d.rounded_rectangle([xx,y,xx+sw,y+sh], radius=max(1,int(2*s)), fill=cols[i])
    cx=x+int((3*sw+2*gap)/2)
    d.line([cx,y-int(7*s),cx,y], fill=(80,80,80), width=max(1,int(2*s)))
    d.ellipse([cx-int(3*s),y-int(10*s),cx+int(3*s),y-int(4*s)], fill=(240,190,60))

def lighter_box(x,y,s):
    w,h=int(18*s),int(32*s)
    return (x,y-int(7*s),x+w,y+h)
def lighter_draw(d,x,y,s):
    w,h=int(18*s),int(32*s)
    d.rounded_rectangle([x,y,x+w,y+h], radius=max(1,int(3*s)), fill=(65,135,220))
    d.rectangle([x+int(2*s),y,x+w-int(2*s),y+int(7*s)], fill=(170,180,190))
    d.ellipse([x+int(5*s),y-int(7*s),x+int(13*s),y+int(2*s)], fill=(255,150,40))

def flammable_box(x,y,s):
    w,h=int(18*s),int(28*s)
    return (x,y-int(5*s),x+w,y+h)
def flammable_draw(d,x,y,s):
    w,h=int(18*s),int(28*s)
    d.rounded_rectangle([x,y,x+w,y+h], radius=max(1,int(3*s)), fill=(245,145,60))
    d.rectangle([x+int(5*s),y-int(5*s),x+int(13*s),y+int(2*s)], fill=(120,70,30))
    d.polygon([(x+int(9*s),y+int(4*s)),(x+int(4*s),y+int(14*s)),(x+int(9*s),y+int(12*s)),(x+int(13*s),y+int(20*s)),(x+int(14*s),y+int(11*s)),(x+int(11*s),y+int(12*s))], fill=(255,240,180))

def blunt_box(x,y,s):
    return (x,y,x+int(28*s),y+int(40*s))
def blunt_draw(d,x,y,s):
    d.rectangle([x+int(10*s),y,x+int(18*s),y+int(30*s)], fill=(110,70,35))
    d.ellipse([x,y+int(22*s),x+int(28*s),y+int(40*s)], fill=(120,75,40))

DRAW={0:(knife_box,knife_draw),1:(gun_box,gun_draw),2:(explosive_box,explosive_draw),3:(lighter_box,lighter_draw),4:(flammable_box,flammable_draw),5:(blunt_box,blunt_draw)}

def overlap(a,b,m=6):
    ax1,ay1,ax2,ay2=a; bx1,by1,bx2,by2=b
    return not(ax2+m<bx1 or bx2+m<ax1 or ay2+m<by1 or by2+m<ay1)

def gen_one(split, idx, rnd):
    img=Image.new('RGB',(IMG,IMG),(240,240,240)); d=ImageDraw.Draw(img); bg(d,rnd)
    objs=[]; boxes=[]
    wanted=rnd.sample(list(range(len(CLASSES))), k=rnd.randint(1,3))
    for cls in wanted:
        box_fn, draw_fn = DRAW[cls]
        for _ in range(50):
            s=rnd.uniform(0.85,1.15); x=rnd.randint(8,72); y=rnd.randint(12,72)
            box=box_fn(x,y,s)
            if box[0]<2 or box[1]<2 or box[2]>IMG-2 or box[3]>IMG-2: continue
            if any(overlap(box,b) for b in boxes): continue
            obj=Obj(cls,x,y,s,box_fn,draw_fn); objs.append(obj); boxes.append(obj.box); break
    if not objs:
        box_fn, draw_fn = DRAW[0]; obj=Obj(0,24,24,1.0,box_fn,draw_fn); objs=[obj]
    for o in objs: o.draw(d)
    img=img.filter(ImageFilter.GaussianBlur(radius=0.3))
    ip=ROOT/'images'/split/f'{split}_{idx:03d}.png'; lp=ROOT/'labels'/split/f'{split}_{idx:03d}.txt'
    ip.parent.mkdir(parents=True, exist_ok=True); lp.parent.mkdir(parents=True, exist_ok=True)
    img.save(ip)
    objs=sorted(objs,key=lambda o: ((o.box[0]+o.box[2])/2, (o.box[1]+o.box[3])/2))
    lp.write_text('\n'.join(o.yolo() for o in objs), encoding='utf-8')

def main():
    for split in COUNTS:
        for p in (ROOT/'images'/split).glob('*'): p.unlink()
        for p in (ROOT/'labels'/split).glob('*'): p.unlink()
    for s,count in COUNTS.items():
        for i in range(1,count+1): gen_one(s,i,random.Random(20260408+1000*list(COUNTS).index(s)+i))
    (ROOT/'classes.txt').write_text('\n'.join(CLASSES), encoding='utf-8')
    yaml='path: {0}\ntrain: images/train\nval: images/val\ntest: images/test\n\nnc: {1}\nnames:\n'.format(ROOT.as_posix(), len(CLASSES))
    yaml+=''.join(f'  {i}: {c}\n' for i,c in enumerate(CLASSES))
    (ROOT/'data.yaml').write_text(yaml, encoding='utf-8')
    (ROOT/'dataset_summary.json').write_text(json.dumps({'image_size':IMG,'classes':CLASSES,'counts':COUNTS}, ensure_ascii=False, indent=2), encoding='utf-8')
    (ROOT/'README.md').write_text('# 数据集说明\n\n已补充完整的 YOLO 格式合成训练集，可直接用于当前项目的训练脚本。\n', encoding='utf-8')
    print('dataset regenerated')

if __name__=='__main__': main()
