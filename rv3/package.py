import zipfile,struct,os,hashlib
from pathlib import Path
apk=Path('../DiPlay-rv2.apk')
assert hashlib.sha256(apk.read_bytes()).hexdigest()=='be2979fe141789391b6017dd791ba27be760d3740ff4a534f9a6cef0181bcec6'
def u(s): return s.encode('utf-16le')
def word(x):return struct.pack('<I',x)
def replace(b,old,new,n=1):
    assert b.count(old)==n and len(old)==len(new)
    return b.replace(old,new)
def package_name(b,n):
    return replace(b,u('com.shihab.diplay.repair1'),u('com.shihab.diplay.repair3'),n)
def manifest(b):
    b=package_name(b,2)
    b=replace(b,u('0.2.13-H52-P21-rv2'),u('0.2.13-H52-P21-rv3'))
    b=replace(b,word(0x10000008)+word(41),word(0x10000008)+word(42))
    tag,header,size,count,styles,flags,start,end=struct.unpack_from('<HHIIIIII',b,8)
    assert (tag,header,styles,flags,end)==(1,28,0,0,0) and start==header+4*count
    label='DiPlay RV3'
    add=struct.pack('<H',len(label))+u(label+'\0')
    add+=b'\0'*(-len(add)%4)
    inc=len(add)+4
    pool=struct.pack('<HHIIIIII',1,header,size+inc,count+1,0,0,start+4,0)
    pool+=b[8+header:8+start]+word(size-start)+b[8+start:8+size]+add
    rest=replace(b[8+size:],word(0xffffffff)+word(0x01000008)+word(0x7f0f0020),word(count)+word(0x03000008)+word(count))
    return b[:4]+word(len(b)+inc)+pool+rest
with zipfile.ZipFile(apk) as z, zipfile.ZipFile('unsigned.apk','w') as out:
    for entry in z.infolist():
        name=entry.filename
        if name in ('META-INF/CERT.SF','META-INF/CERT.RSA','META-INF/MANIFEST.MF'): continue
        data=z.read(entry)
        if name=='AndroidManifest.xml': data=manifest(data)
        if name=='resources.arsc': data=package_name(data,1)
        if name=='classes2.dex': data=Path('classes2.dex').read_bytes()
        out.writestr(name,data,compress_type=entry.compress_type)
