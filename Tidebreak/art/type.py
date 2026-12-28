"""Build Tidebreak Pixel from the 12 px proportional zh-Hans Fusion Pixel release.
Usage: python3 art/type.py <extracted 12px proportional TTF archive>
The game reads only the checked-in TTFs. No system fonts or downloads at runtime.
"""
import copy
import hashlib
from pathlib import Path
import sys

from fontTools import subset
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont

SOURCE = 'fusion-pixel-12px-proportional-zh_hans.ttf'
src = Path(sys.argv[1])
out = Path('app/src/main/assets/fonts')
out.mkdir(parents=True, exist_ok=True)
chars = set(chr(n) for n in range(32, 127)) | set("−·×°≥—…–％")
for p in Path('app/src/main/java/io/tidebreak').glob('*.java'):
    chars.update(c for c in p.read_text() if ord(c) > 127)

# These signs are not in the base font. Keep the minus as wide as a digit.
SIGNS = {
    '−': ['.....', '.....', '.....', '.....', '#####', '.....', '.....', '.....', '.....'],
    '≥': ['#.....', '.##...', '...##.', '.....#', '...##.', '.##...', '#.....', '......', '######'],
}


def symbol(f, char, rows):
    pen = TTGlyphPen(None)
    for j, row in enumerate(rows):
        x = 0
        while x < len(row):
            if row[x] == '.':
                x += 1
                continue
            end = x + 1
            while end < len(row) and row[end] == '#':
                end += 1
            y = (9 - j) * 100
            pen.moveTo((100*x, y))
            pen.lineTo((100*end, y))
            pen.lineTo((100*end, y-100))
            pen.lineTo((100*x, y-100))
            pen.closePath()
            x = end
    key = 'uni%04X' % ord(char)
    f['glyf'][key] = pen.glyph()
    f['hmtx'][key] = ((len(rows[0])+1)*100, 0)
    for table in f['cmap'].tables:
        if table.isUnicode():
            table.cmap[ord(char)] = key


def sign(n):
    return (n > 0) - (n < 0)


def weight(f, bold):
    # Each source pixel is a 100-unit square. Move the outside and counter edges
    # independently, keeping corners square and at least 64% of each internal opening.
    order = f.getGlyphOrder()
    for name in order:
        glyph = f['glyf'][name]
        if glyph.numberOfContours == 0:
            continue
        pts, ends, _ = glyph.getCoordinates(f['glyf'])
        original = list(pts)
        advance, _ = f['hmtx'][name]
        wide = advance >= 1100
        dx, dy = (14, 9) if bold else (3, 2)
        # Narrow Latin stems need more weight. Full-width ideographs get a little tracking.
        if bold and not wide:
            dx, dy = 18, 11
        pad = (38 if wide else 20) if bold else (24 if wide else 6)
        first = 0
        for end in ends:
            for i in range(first, end + 1):
                x, y = original[i]
                ax, ay = original[end if i == first else i-1]
                bx, by = original[first if i == end else i+1]
                if (ax != x and ay != y) or (bx != x and by != y):
                    raise ValueError('Expected an orthogonal pixel contour in ' + name)
                pts[i] = (x - dx * sign(by-ay) + pad//2, y + dy * sign(bx-ax))
            first = end+1
        glyph.recalcBounds(f['glyf'])
        f['hmtx'][name] = (advance + pad, glyph.xMin)
    table = f.getBestCmap()
    if len({f['hmtx'][table[ord(c)]][0] for c in '0123456789−'}) != 1:
        raise ValueError('Variable-width counter')
    h = f['hhea']
    os = f['OS/2']
    h.ascent = os.sTypoAscender = 1140
    h.descent = os.sTypoDescender = -240
    h.lineGap = os.sTypoLineGap = 0
    os.usWinAscent = max(os.usWinAscent, 1340)
    os.usWinDescent = max(os.usWinDescent, 340)
    os.usWeightClass = 700 if bold else 500
    os.fsSelection = (1 << 5) if bold else (1 << 6)
    f['head'].macStyle = int(bold)


base = TTFont(src / SOURCE, recalcTimestamp=False)
if base['head'].unitsPerEm != 1200:
    raise ValueError('Use the 12 px proportional outline release')
options = subset.Options()
options.name_IDs = [0, 1, 2, 3, 4, 5, 6, 13, 14]
options.layout_features = []
trim = subset.Subsetter(options=options)
trim.populate(text=''.join(sorted(chars)))
trim.subset(base)
for tag in ['GPOS', 'GSUB', 'vhea', 'vmtx']:
    if tag in base:
        del base[tag]
for char, rows in SIGNS.items():
    if ord(char) not in base.getBestCmap():
        symbol(base, char, rows)
missing = chars-set(map(chr, base.getBestCmap()))
if missing:
    raise SystemExit('Missing glyphs: '+''.join(sorted(missing)))

for style in ['Medium', 'Bold']:
    font = copy.deepcopy(base)
    weight(font, style == 'Bold')
    family = 'Tidebreak Pixel'
    names = {1: family, 2: style, 3: family+' '+style+' 1.0',
             4: family+' '+style, 6: 'TidebreakPixel-'+style,
             14: 'https://openfontlicense.org/'}
    for rec in font['name'].names:
        if rec.nameID in names:
            rec.string = names[rec.nameID].encode(rec.getEncoding())
    font.save(out/(style+'.ttf'))

for path in [src/'OFL.txt', *sorted((src/'LICENSES').glob('*/*.txt'))]:
    file = out/path.relative_to(src)
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text('\n'.join(line.rstrip() for line in path.read_text().splitlines()).rstrip()+'\n')
print(len(chars), 'glyphs in each weight. Source SHA-256', hashlib.sha256((src/SOURCE).read_bytes()).hexdigest())
