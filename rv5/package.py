import zipfile, struct, hashlib
from pathlib import Path
apk=Path('../DiPlay-rv4.apk')
assert hashlib.sha256(apk.read_bytes()).hexdigest()=='aac6dfca21a4163248795faf4b93550dc439680b81894e75e2f535e41d10640f'
def u(s):return s.encode('utf-16le')
def version(code):return struct.pack('<II',0x10000008,code)
with zipfile.ZipFile(apk) as z,zipfile.ZipFile("unsigned.apk","w") as out:
    for entry in z.infolist():
        n=entry.filename
        if n in ('META-INF/ANDROIDD.SF','META-INF/ANDROIDD.RSA','META-INF/MANIFEST.MF'): continue
        data=z.read(entry)
        if n=='AndroidManifest.xml':
            for a,b in [(version(43),version(44)),(u('DiPlay RV4'),u('DiPlay RV5')),(u('0.2.13-H52-P21-rv4'),u('0.2.13-H52-P21-rv5'))]:
                assert data.count(a)==1 and len(a)==len(b)
                data=data.replace(a,b)
        if n=='classes2.dex':data=Path('classes2.dex').read_bytes()
        out.writestr(n,data,compress_type=entry.compress_type)
