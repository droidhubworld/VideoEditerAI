"""Desktop export: keyframe wali overlay ka naap opacity / fade / crop ke saath bhi badle. Paanch dabbe, har ek ka naap 0.5 -> 1.0 -> 1.5 hona chahiye (~10 s)."""
import os,json,shutil,subprocess,sys
from PIL import Image,ImageDraw; import numpy as np
W=os.path.expanduser('~/.cache/videomaker-work/'); d=W+'d_ks'; T='/Volumes/MyExternalDrive/VideoEditor/Tools/'
shutil.rmtree(d,ignore_errors=True); os.makedirs(d); im=Image.new('RGB',(400,400),(255,0,0)); im.save(d+'/r.jpg'); Image.new('RGB',(1080,1920),(20,20,20)).save(d+'/b.jpg')
K=[[0.0,.5,0,0,0,1],[.8,1.0,0,0,0,1],[2.0,1.5,0,0,0,1]]
def o(x,y,**k): return dict(dict(image=d+'/r.jpg',start=0.0,duration=2.0,x=x,y=y,width=.3,volume=0.0,keyTrack=K),**k)
V=[('sada',{}),('opacity',dict(opacity=.6)),('crop',dict(crop=[.2,.2,.6,.6])),('alpha',dict(keyTrack=[[*r[:5],a] for r,a in zip(K,(.2,1,1))])),('lamba',dict(start=-0.0,duration=3.0)),('anim',dict(keyTrack=[],animIn='bigzoom',animSeconds=1.0))]
json.dump(dict(format='9:16',scenes=[dict(video=d+'/b.jpg',start=0,speed=1,motion='none',duration=2.0,lines=[],volume=0)],overlays=[o(.25+.5*(i%2),.17+.3*(i//2),**v) for i,(n,v) in enumerate(V)]),open(d+'/reel.json','w'))
r=subprocess.run([sys.executable,T+'makereel.py',d],capture_output=True,text=True); print(r.returncode,r.stderr[-300:])
for t in (.03,.8,1.4,1.9):
    subprocess.run(['ffmpeg','-v','error','-y','-ss',str(t),'-i',d+'/final.mp4','-frames:v','1',W+'x.png']); a=np.asarray(Image.open(W+'x.png').convert('RGB')).astype(int); red=(a[:,:,0]-a[:,:,1])>40; H,Wd=red.shape
    print(t,{n:round((red[int((.17+.3*(i//2))*H)][(i%2)*Wd//2:(i%2+1)*Wd//2]).sum()/(.3*Wd),2) for i,(n,_) in enumerate(V)})
