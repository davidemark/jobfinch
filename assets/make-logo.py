"""Draws the JobFinch logo: a pixel-art canary, with the same empty margin on all four sides.

Usage: python3 make-logo.py <output.png> <pixel size> <margin in pixels>
Example: python3 make-logo.py jobfinch-logo.png 12 4
The copy in src/main/resources/notification (used inside the digest email) is made with pixel size 4:
  python3 assets/make-logo.py src/main/resources/notification/jobfinch-logo.png 4 4
Only the standard library is needed. The picture is part of the project (all rights reserved,
see LICENSE).
"""
import sys,zlib,struct,math
N=40
g={}
def put(x,y,c): g[(x,y)]=c
def ell(cx,cy,rx,ry,col,fn=None):
    for y in range(N):
        for x in range(N):
            nx=(x+.5-cx)/rx; ny=(y+.5-cy)/ry
            if nx*nx+ny*ny<=1:
                put(x,y,fn(nx,ny) if fn else col)
Y=(255,214,56); YL=(255,240,150); YS=(236,170,24); YD=(200,125,16)
O=(245,140,50); OD=(205,95,30); K=(54,38,32); W=(255,255,255); P=(255,150,110)
def body(nx,ny):
    if nx+ny>0.55 and nx>-0.2: return YS
    if nx+ny<-0.85: return YL
    return Y
# tail (behind body): a tapered diagonal of feathers
for i in range(10):
    cx=9-i; cy=20+i*0.75
    th=3 if i<7 else 2
    for dx in range(th):
        for dy in range(th):
            put(int(cx)+dx,int(cy)+dy,YD if (dx+dy)>=th-1 else YS)
ell(17,22,11.5,9.5,None,body)
ell(21,13,8,7.5,None,body)
# belly
ell(19,26,6.5,4.5,None,lambda nx,ny: YL if ny<0.6 else (255,225,110))
# wing
ell(13,22,6.5,4.2,None,lambda nx,ny: YD if nx+ny>0.4 else YS)
for (x,y) in [(6,25),(7,26),(8,26),(5,24),(6,24)]: put(x,y,YD)
# cheek
ell(23.5,17,1.8,1.4,P)
# beak, joined to the head
for y,(x0b,x1b,c) in enumerate([(28,32,O),(28,33,O),(28,33,OD),(28,32,OD)]):
    for x in range(x0b,x1b+1): put(x,11+y,c)
# eye
for x,y in [(23,11),(24,11),(23,12),(24,12),(23,13),(24,13)]: put(x,y,K)
put(23,11,W)
# legs
for lx in (16,22):
    for y in range(31,35): put(lx,y,OD); put(lx+1,y,O)
    for x in range(lx-2,lx+3): put(x,35,O if x>=lx else OD)
# outline
fill=set(g)
for (x,y) in list(fill):
    for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
        q=(x+dx,y+dy)
        if q not in fill: g[q]=K
xs=[p[0] for p in g]; ys=[p[1] for p in g]
x0,x1,y0,y1=min(xs),max(xs),min(ys),max(ys)
w,h=x1-x0+1,y1-y0+1
m=int(sys.argv[3]) if len(sys.argv)>3 else 4
CW,CH=w+2*m,h+2*m
ox=m-x0; oy=m-y0
sc=int(sys.argv[2])
rows=[[None]*CW for _ in range(CH)]
for (x,y),c in g.items(): rows[y+oy][x+ox]=c
raw=b''
for yy in range(CH*sc):
    raw+=b'\x00'; r=rows[yy//sc]
    for xx in range(CW*sc):
        c=r[xx//sc]; raw+=bytes(c+(255,)) if c else bytes((0,0,0,0))
def ch(t,d): return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
open(sys.argv[1],'wb').write(b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',CW*sc,CH*sc,8,6,0,0,0))+ch(b'IDAT',zlib.compress(raw,9))+ch(b'IEND',b''))
print('figure',w,'x',h,'canvas',CW,'x',CH,'margins L/R/T/B',ox+x0,CW-(ox+x1+1),oy+y0,CH-(oy+y1+1))
