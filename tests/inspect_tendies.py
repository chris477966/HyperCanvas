"""Read-only structural inventory. python3 inspect_tendies.py PATH ... > inventory.csv"""
import sys,csv,zipfile,collections,pathlib,xml.etree.ElementTree as ET
def inspect(f):
    with zipfile.ZipFile(f) as z:
        a=[p for p in z.infolist() if not p.is_dir() and '__macosx/' not in p.filename.lower()]
        ext=collections.Counter(pathlib.Path(p.filename).suffix.lower() for p in a)
        tags=set();keys=set();states=set();errors=0;n=0;total=0
        for p in a:
            if p.filename.lower().split('/')[-1]!='main.caml':continue
            n+=1;total+=p.file_size
            if total>32*1024**2 or p.file_size>8*1024**2:errors+=1;continue
            data=z.read(p)
            if b'<!DOCTYPE' in data.upper():errors+=1;continue
            try:root=ET.fromstring(data)
            except ET.ParseError:errors+=1;continue
            for e in root.iter():
                t=e.tag.split('}')[-1]
                if t.startswith(('CA','LK')):tags.add(t)
                if e.get('type','').startswith(('CA','LK')):tags.add(e.get('type'))
                if e.get('keyPath'):keys.add(e.get('keyPath'))
                if t=='LKState' or t=='CAState':states.add(e.get('name','?'))
        return [pathlib.Path(f).name,any('container/' in p.filename.lower() for p in a),n,errors,ext['.js'],sum(ext[k] for k in ('.mp4','.mov','.m4v')),sum(ext[k] for k in ('.png','.jpg','.jpeg','.webp','.heic')),*( '|'.join(sorted(v)) for v in (states,keys,tags))]
if __name__=='__main__':
    w=csv.writer(sys.stdout);w.writerow('file container main_caml skipped_or_invalid js video images states keyPaths CA_types'.split())
    for f in sys.argv[1:]:
        try:w.writerow([("'"+x if isinstance(x,str) and x.startswith(('=','+','-','@')) else x) for x in inspect(f)])
        except Exception as ex:print(f,type(ex).__name__,file=sys.stderr)
