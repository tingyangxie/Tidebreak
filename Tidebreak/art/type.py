"""Build two offline UI weights from the Google Fonts Noto Sans SC variable source.
Run inside Tidebreak: python3 art/type.py <folder with NotoSansSC.ttf and OFL.txt>
Only required after adding new code points to the game text.
"""
import sys
from pathlib import Path
from fontTools import subset
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

src = Path(sys.argv[1])
out = Path('app/src/main/assets/fonts')
out.mkdir(parents=True,exist_ok=True)
license_lines = (src / 'OFL.txt').read_text().splitlines()
(out / 'OFL.txt').write_text('\n'.join(line.rstrip() for line in license_lines).rstrip() + '\n')
chars = set(chr(n) for n in range(32,127)) | set("−·×°≥—…–％")
for p in Path('app/src/main/java/io/tidebreak').glob('*.java'):
    chars.update(c for c in p.read_text() if ord(c)>127 and c not in '\t\r\n')
base = TTFont(src / 'NotoSansSC.ttf',recalcTimestamp=False)
options = subset.Options()
options.name_IDs=[0,1,2,3,4,5,6,13,14]
options.layout_features=['kern','tnum','locl','ccmp']
sub = subset.Subsetter(options=options)
sub.populate(text=''.join(sorted(chars)))
sub.subset(base)
missing=chars-set(map(chr,base.getBestCmap()))
if missing: raise SystemExit('Missing characters: '+str(missing))
for name,weight in [('Medium',520),('Bold',760)]:
    f=instantiateVariableFont(base,{'wght':weight},inplace=False)
    f.recalcTimestamp=False
    for rec in f['name'].names:
        value={1:'Tidebreak Sans',2:name,3:'Tidebreak Sans '+name+' 1.0',4:'Tidebreak Sans '+name,6:'TidebreakSans-'+name}.get(rec.nameID)
        if value:rec.string=value.encode(rec.getEncoding())
    f.save(out/(name+'.ttf'))
print(len(chars),'characters in both offline weights')
