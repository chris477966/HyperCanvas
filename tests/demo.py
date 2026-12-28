import struct,zlib,zipfile
def chunk(kind,data):
    return struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data))
def png(rgb):
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',64,128,8,2,0,0,0))+chunk(b'IDAT',zlib.compress((b'\0'+bytes(rgb)*64)*128))+chunk(b'IEND',b'')
with zipfile.ZipFile('demo.tendies','w') as z:
    z.writestr('Scene.ca/main.caml','<caml><CALayer><animations><animation type="CAKeyframeAnimation" keyPath="contents" duration="1" repeatCount="inf"><values><CGImage src="a.png"/><CGImage src="b.png"/></values></animation></animations></CALayer></caml>')
    z.writestr('Scene.ca/a.png',png((10,100,140)))
    z.writestr('Scene.ca/b.png',png((70,45,150)))
