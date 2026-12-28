import struct,zlib,zipfile
def chunk(kind,data):
    return struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data))
def png(rgb):
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',64,128,8,2,0,0,0))+chunk(b'IDAT',zlib.compress((b'\0'+bytes(rgb)*64)*128))+chunk(b'IEND',b'')
with zipfile.ZipFile('demo.tendies','w') as z:
    z.writestr('Scene.ca/main.caml','<caml><CALayer><animations><animation type="CAKeyframeAnimation" keyPath="contents" duration="1" repeatCount="inf"><values><CGImage src="a.png"/><CGImage src="b.png"/></values></animation></animations></CALayer></caml>')
    z.writestr('Scene.ca/a.png',png((10,100,140)))
    z.writestr('Scene.ca/b.png',png((70,45,150)))

# Original geometric sample with independent background and animated foreground.
import math
def draw(w,h,fn):
    data=b''.join(b'\0'+bytes(v for x in range(w) for v in fn(x,y)) for y in range(h))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(data))+chunk(b'IEND',b'')
def sky(x,y):
    if (x*73+y*19)%1799==0:return (210,240,255,220)
    k=math.exp(-((x-90)**2+(y-235)**2)/8000)
    return (int(10+25*k),int(15+50*k),int(42+91*k),255)
def planet(x,y):
    r=math.hypot(x-96,y-96)
    if 1>abs(math.hypot((x-96)/82,(y-96)/23)-1)*8 and (y>96 or r>51):return (255,201,130,255)
    if r>51:return (0,0,0,0)
    return (int(85+x*.7),int(245-y*.7),220,255)
with zipfile.ZipFile('orbit.tendies','w') as z:
    z.writestr('Orbit_Background.ca/main.caml','<caml><CALayer bounds="0 0 400 840"><contents src="sky.png"/></CALayer></caml>')
    z.writestr('Orbit_Background.ca/sky.png',draw(200,420,sky))
    z.writestr('Orbit_Floating.ca/planet 1.png',draw(192,192,planet))
    z.writestr('Orbit_Floating.ca/main.caml','''<caml xmlns="http://www.apple.com/CoreAnimation/1.0"><CALayer bounds="0 0 400 840"><sublayers>
    <CALayer bounds="0 0 180 180" position="100 420"><contents><CGImage src="planet%201.png"/></contents><animations>
    <animation type="CAKeyframeAnimation" keyPath="position.x" duration="2" repeatCount="inf"><keyTimes><real value="0"/><real value=".25"/><real value="1"/></keyTimes><values><real value="100"/><real value="300"/><real value="100"/></values></animation>
    <animation type="CABasicAnimation" keyPath="opacity" duration="2" repeatCount="inf" autoreverses="1" fromValue="1" toValue=".5"/>
    <animation type="CABasicAnimation" keyPath="transform.rotation.z" duration="5" repeatCount="inf" fromValue="0" toValue="6.283185"/>
    <animation type="CABasicAnimation" keyPath="transform.scale" duration="1" repeatCount="inf" autoreverses="1" fromValue=".75" toValue="1.1"/>
    </animations></CALayer></sublayers></CALayer></caml>''')

# Regression: a valid PNG above the former 8 MiB per-image limit.
with zipfile.ZipFile('demo.tendies') as source, zipfile.ZipFile('large.tendies','w',zipfile.ZIP_DEFLATED) as z:
    raw=(b'\0'+bytes((10,100,140))*2048)*1536
    large=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',2048,1536,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(raw,0))+chunk(b'IEND',b'')
    assert len(large)>8*1024*1024
    for name in source.namelist():
        z.writestr(name,large if name.endswith('a.png') else source.read(name))
