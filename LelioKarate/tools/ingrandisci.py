# Ingrandisce 4 volte i loghi con Real-ESRGAN (pesi RealESRGAN_x4plus_anime_6B.pth). python ingrandisci.py pesi.pth in.png out.png. © Roberto Di Flumeri
import sys,torch,numpy as np
from torch import nn
import torch.nn.functional as F
from PIL import Image
class D(nn.Module):
    def __init__(s,n=64,g=32):
        super().__init__()
        for i in range(5): setattr(s,f'conv{i+1}',nn.Conv2d(n+i*g,g if i<4 else n,3,1,1))
    def forward(s,x):
        f=[x]
        for i in range(4): f.append(F.leaky_relu(getattr(s,f'conv{i+1}')(torch.cat(f,1)),.2))
        return s.conv5(torch.cat(f,1))*.2+x
class R(nn.Module):
    def __init__(s): super().__init__(); s.rdb1=D();s.rdb2=D();s.rdb3=D()
    def forward(s,x): return s.rdb3(s.rdb2(s.rdb1(x)))*.2+x
class N(nn.Module):
    def __init__(s,b=6):
        super().__init__(); c=lambda a,z:nn.Conv2d(a,z,3,1,1)
        s.conv_first=c(3,64);s.body=nn.Sequential(*[R() for _ in range(b)]);s.conv_body=c(64,64);s.conv_up1=c(64,64);s.conv_up2=c(64,64);s.conv_hr=c(64,64);s.conv_last=c(64,3)
    def forward(s,x):
        f=s.conv_first(x);f=f+s.conv_body(s.body(f));l=lambda t:F.leaky_relu(t,.2);u=lambda t:F.interpolate(t,scale_factor=2,mode='nearest')
        return s.conv_last(l(s.conv_hr(l(s.conv_up2(u(l(s.conv_up1(u(f)))))))))
n=N();n.load_state_dict(torch.load(sys.argv[1],weights_only=True,map_location='cpu')['params_ema']);n.eval();torch.set_num_threads(4)
for a,o in zip(sys.argv[2::2],sys.argv[3::2]):
    x=torch.from_numpy(np.asarray(Image.open(a).convert('RGB')).copy()).permute(2,0,1)[None].float()/255;_,_,H,W=x.shape;out=torch.zeros(1,3,H*4,W*4);T=128;P=12
    x=F.pad(x,(P,P,P,P),mode='reflect')
    with torch.no_grad():
        for y in range(0,H,T):
            for z in range(0,W,T):
                h=min(T,H-y);w=min(T,W-z);r=n(x[:,:,y:y+h+2*P,z:z+w+2*P]);out[:,:,y*4:(y+h)*4,z*4:(z+w)*4]=r[:,:,P*4:(P+h)*4,P*4:(P+w)*4]
    Image.fromarray((out[0].clamp(0,1).permute(1,2,0).numpy()*255).round().astype('uint8')).save(o);print(o,flush=True)
