import numpy as np, wave, subprocess, json, os, random
from PIL import Image, ImageDraw, ImageFilter
R=44100; A='src/main/resources/assets/allclear'; rng=np.random.default_rng(7)
def t(d): return np.arange(int(R*d))/R
def noise(d): return rng.uniform(-1,1,int(R*d))
def lp(x,n): return np.convolve(x,np.ones(n)/n,'same')
def env(x,a=.005,r=.1):
    a,r=int(R*a),int(R*r); e=np.ones(len(x)); e[:a]=np.linspace(0,1,a); e[-r:]*=np.linspace(1,0,r); return x*e
def save(name,x,peak=.9):
    x=x/np.abs(x).max()*peak; w=wave.open('/tmp/a.wav','wb'); w.setparams((1,2,R,0,'NONE','')); w.writeframes((x*32767).astype('<i2').tobytes()); w.close()
    subprocess.run(['ffmpeg','-v','error','-y','-i','/tmp/a.wav','-c:a','libvorbis','-q:a','3',f'{A}/sounds/{name}.ogg'],check=True)
x=t(1.6); f=900+500*np.sin(2*np.pi*31*x)-250*x
save('scream',env(np.tanh(4*(np.sin(2*np.pi*np.cumsum(f)/R)+np.sin(2*np.pi*np.cumsum(f*1.414)/R)+noise(1.6))),.002,.4),.95)
x=t(3); f=55+12*np.sin(2*np.pi*3*x)
save('growl',env(np.tanh(3*np.sin(2*np.pi*np.cumsum(f)/R+4*lp(noise(3),300)*8))*(.6+.4*np.sin(2*np.pi*23*x)),.3,.8),.7)
s=np.zeros(int(R*2.5))
for _ in range(45):
    i=rng.integers(0,len(s)-3000); n=rng.integers(200,2500); s[i:i+n]+=noise(3000)[:n]*np.exp(-np.arange(n)/(n/6))
save('clicks',s,.7)
x=t(5); b=env(lp(noise(5),60)*(np.clip(np.sin(2*np.pi*.4*x),0,1)**2),.1,.5); save('breath',b,.6)
s=np.zeros(int(R*1.0))
for at in (0,.28):
    y=t(.2); i=int(at*R); s[i:i+len(y)]+=np.sin(2*np.pi*50*y)*np.exp(-y*18)
save('heartbeat',s,.9)
x=t(4); f=np.where((x*2).astype(int)%2==0,853,960)
save('alarm',env(np.tanh(2*(np.sin(2*np.pi*f*x)+np.sin(2*np.pi*1050*x))),.01,.1),.8)
x=t(8); f=300+350*np.clip(np.sin(2*np.pi*x/8),0,1)
save('siren',env(np.tanh(1.5*np.sin(2*np.pi*np.cumsum(f)/R)),1,1.5),.7)
x=t(1.2); save('glitch',env(np.sign(np.sin(2*np.pi*np.repeat(rng.uniform(60,3000,48),len(x)//48+1)[:len(x)]*x))*(rng.random(len(x))>.1),.002,.05),.6)
x=t(.7); save('boom',env(np.sin(2*np.pi*np.cumsum(70-45*x)/R)*np.exp(-x*4)+lp(noise(.7),30)*np.exp(-x*9),.002,.1),.95)
x=t(2); save('error',env((np.sin(2*np.pi*440*x)+np.sin(2*np.pi*466*x))*np.exp(-x*3)),.6)
def voice(name,text,rate):
    subprocess.run(['ffmpeg','-v','error','-y','-f','lavfi','-i',f"flite=text='{text}':voice=kal16",'-ar',str(R),'-ac','1','/tmp/v.wav'],check=True)
    w=wave.open('/tmp/v.wav'); v=np.frombuffer(w.readframes(w.getnframes()),'<i2').astype(float)/32768; w.close()
    v=np.interp(np.arange(0,len(v)-1,rate),np.arange(len(v)),v)
    d=int(.11*R); e=np.concatenate([v,np.zeros(d*3)]); e[d:d+len(v)]+=.45*v; e[2*d:2*d+len(v)]+=.2*v
    save(name,np.tanh(2.5*e)+.04*noise(len(e)/R+.001)[:len(e)],.85)
voice('rec_test','This is a test of the emergency system. Do not be alarmed. Stay indoors.',.92)
voice('rec_operator','If you hear this, I was the operator before you. It learned the all clear. Do not answer it.',1.0)
voice('rec_mimic','All clear. All clear. You can come out now. I am you. All clear.',.68)
voice('rec_count','Seven. Six. Five. It is standing behind the recording. Four.',.8)
names='scream growl clicks breath heartbeat alarm siren glitch boom error rec_test rec_operator rec_mimic rec_count'.split()
json.dump({n:{"subtitle":"subtitle.allclear."+n,"sounds":[{"name":"allclear:"+n,"stream":n.startswith('rec_')}]} for n in names},open(A+'/sounds.json','w'),indent=1)
lang={"subtitle.allclear."+n:("Recorded voice" if n.startswith('rec_') else n.capitalize()) for n in names}
lang.update({"entity.allclear.announcer":"The Announcer","key.categories.allclear":"ALL CLEAR","key.allclear.emergency":"Emergency horror shutdown","key.allclear.computer":"Open ALL CLEAR computer","key.allclear.settings":"ALL CLEAR settings"})
json.dump(lang,open(A+'/lang/en_us.json','w'),indent=1)
# skin
n=rng.normal(0,14,(128,128,1)); base=np.clip(np.array([96,88,86])+n,0,255).astype(np.uint8)
im=Image.fromarray(base,'RGB').convert('RGBA'); d=ImageDraw.Draw(im)
for _ in range(60):
    x,y=random.randrange(128),random.randrange(128)
    for _ in range(14):
        d.point((x,y),fill=(52,14,22,255)); x+=random.choice((-1,0,1)); y+=1
eyes=Image.new('RGBA',(128,128),(0,0,0,0)); e=ImageDraw.Draw(eyes)
def face(u,v,w,dep,pts,mouth=None):
    for px,py in pts:
        x,y=u+dep+px,v+dep+py; d.point((x,y),fill=(0,0,0,255)); e.point((x,y),fill=(235,245,255,255))
    if mouth:
        my=v+dep+mouth
        for i in range(w): d.line((u+dep+i,my,u+dep+i,my+1+(i%2)),fill=(20,0,0,255)); d.point((u+dep+i,my+(i%2)*2),fill=(225,215,190,255))
face(0,0,4,7,[(1,2),(2,5)],8)     # left head half
face(24,0,4,7,[(1,3),(2,3),(1,7)],9) # right head half
face(48,0,10,3,[(2,2),(7,3),(5,7)],9) # chest face
im.save(A+'/textures/entity/announcer.png'); eyes.save(A+'/textures/entity/announcer_eyes.png')
S=256; g=Image.new('RGB',(S,S),(0,0,0)); d=ImageDraw.Draw(g)
d.ellipse((52,4,204,252),fill=(150,140,134))
for box in ((70,62,112,112),(146,46,178,78),(150,104,190,130),(108,30,122,42)):
    d.ellipse(box,fill=(0,0,0)); cx,cy=(box[0]+box[2])//2,(box[1]+box[3])//2; d.ellipse((cx-3,cy-3,cx+3,cy+3),fill=(240,245,255))
d.polygon([(96,140),(168,150),(150,246),(116,240)],fill=(18,0,0))
for i in range(9):
    x=98+i*8; d.polygon([(x,141),(x+7,142),(x+3,160+random.randrange(18))],fill=(215,205,180)); d.polygon([(x+10,232),(x+17,233),(x+13,205+random.randrange(16))],fill=(200,190,165))
for _ in range(25):
    x,y=random.randrange(60,196),random.randrange(10,245); d.line([(x,y),(x+random.randrange(-20,20),y+random.randrange(30))],fill=(55,12,18),width=1)
a=np.array(g.filter(ImageFilter.GaussianBlur(.8))).astype(float)+rng.normal(0,18,(S,S,1))
Image.fromarray(np.clip(a,0,255).astype(np.uint8)).save(A+'/textures/gui/face.png')
