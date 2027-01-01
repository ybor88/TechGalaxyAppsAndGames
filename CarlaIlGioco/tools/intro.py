# Ricava l'intro di Carla dal logo ingrandito (LelioKarate/tools/ingrandisci.py), senza le scritte piccole. © Roberto Di Flumeri
import numpy as np
from PIL import Image,ImageFilter
P='C:/TechGalaxyAppsAndGames/AIForge/pwa/CarlaIlGioco/'
c=Image.open('carla.png').convert('RGB');a=np.asarray(c).astype(float)
X0,Y0,X1,Y1=8,14,866,1238
M=np.zeros(a.shape[:2],bool)
for x0,y0,x1,y1 in [(125,88,470,345),(75,112,470,345),(30,142,470,345),(430,145,535,250),(120,345,402,430),(30,440,402,508),(38,518,350,592),(38,592,334,642),(34,648,364,789),(466,258,496,300),(0,1228,330,1400)]: M[y0:y1,x0:x1]=1
# riempimento per diffusione, a piramide
def fill(a,M):
    h,w=M.shape
    if min(h,w)<12 or not M.any(): b=a.copy(); b[M]=a[~M].mean(0) if (~M).any() else 0; return b
    H,W=(h+1)//2,(w+1)//2; k=(~M).astype(float); pad=lambda z:np.pad(z,((0,H*2-h),(0,W*2-w))+((0,0),)*(z.ndim-2))
    K=pad(k).reshape(H,2,W,2).sum((1,3)); S=pad(a*k[...,None]).reshape(H,2,W,2,3).sum((1,3)); s=S/np.maximum(K,1)[...,None]
    s=fill(s,K==0); b=a.copy(); u=s.repeat(2,0).repeat(2,1)[:h,:w]; b[M]=u[M]
    for _ in range(40):
        q=np.pad(b,((1,1),(1,1),(0,0)),'edge'); m=(q[:-2,1:-1]+q[2:,1:-1]+q[1:-1,:-2]+q[1:-1,2:])/4; b[M]=m[M]
    return b
b=fill(a,M)
Image.fromarray(b.clip(0,255).astype('uint8')).crop((X0,Y0,X1,Y1)).save(P+'intro.webp',quality=90,method=6)
# marchio scritto: ricavo la trasparenza dal fondo
x0,y0,x1,y1=30,85,535,345; f=b[y0:y1,x0:x1]; t=a[y0:y1,x0:x1]; al=(1-(t/f)).max(2); al=np.clip((al-.06)/.5,0,1); col=np.clip((t-f*(1-al[...,None]))/np.maximum(al,.02)[...,None],0,255)
Z=M[y0:y1,x0:x1]; al=al*Z; Image.fromarray(np.dstack([col,al*255]).astype('uint8')).save(P+'scritta.webp',quality=92,method=6)
c.crop((375,262,855,742)).save(P+'carla.webp',quality=88,method=6)
i=Image.open(P+'intro.webp').convert('RGBA'); s=Image.open(P+'scritta.webp'); i.paste(s,(22,71),s); i.convert('RGB').save('pr.png'); 
