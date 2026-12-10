"""Rebuild the original pixel-art cape atlases. Run from the repository root."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageOps

OUT = Path('common/src/main/resources/assets/easyclient/capes')


def face(name):
    im = Image.new('RGB', (10, 16))
    d = ImageDraw.Draw(im)
    if name == 'easyclient':
        d.rectangle((0, 0, 9, 15), fill='#21183d')
        d.polygon([(0, 1), (9, 5), (9, 14), (0, 10)], fill='#673faf')
        d.line([(7, 4), (3, 4), (3, 10), (7, 10)], fill='#e8faff', width=2)
        d.line((4, 7, 6, 7), fill='#60e5e0')
        d.line((1, 13, 8, 15), fill='#ac81ff')
    elif name == 'crimson':
        d.rectangle((0, 0, 9, 15), fill='#291826')
        d.polygon([(0, 15), (0, 9), (3, 11), (4, 3), (6, 7), (8, 1), (9, 12), (9, 15)], fill='#b3314f')
        d.polygon([(2, 15), (3, 10), (5, 12), (7, 6), (8, 13), (7, 15)], fill='#ff8850')
        d.line((4, 15, 6, 12), fill='#fff2a1', width=2)
    elif name == 'galaxy':
        d.rectangle((0, 0, 9, 15), fill='#131735')
        d.ellipse((2, 5, 8, 11), fill='#9671d9'); d.arc((-1, 6, 11, 10), 0, 195, fill='#71f0ef')
        d.point([(1, 2), (7, 3), (0, 11), (5, 14), (9, 12)], fill='#fff8e4')
        d.line((2, 0, 2, 2), fill='#ffbace'); d.line((1, 1, 3, 1), fill='#ffbace')
    elif name == 'ocean':
        d.rectangle((0, 0, 9, 15), fill='#122f50')
        for y, col in [(4, '#27678a'), (8, '#219a9c'), (12, '#5cdbbf')]:
            wave = [(0,y+1),(2,y),(4,y+1),(6,y+1),(8,y-1),(9,y-1)]
            d.polygon(wave + [(9,15),(0,15)], fill=col); d.line(wave, fill='#a1f4dd')
    else:
        for y in range(16):
            d.line((0,y,9,y), fill=['#5b457b','#aa5681','#e58370','#ffc981'][min(3,y//3)])
        d.ellipse((4,4,8,8), fill='#fff0aa')
        d.polygon([(0,10),(2,7),(6,12),(9,9),(9,15),(0,15)], fill='#815777')
        d.polygon([(0,14),(4,11),(6,12),(9,10),(9,15),(0,15)], fill='#343751')
    return im


for name in ('easyclient','crimson','galaxy','ocean','sunset'):
    front = face(name); reverse = ImageOps.mirror(front).point(lambda c: c * 3 // 4)
    atlas = Image.new('RGBA', (64, 32))
    atlas.paste(front, (1,1)); atlas.paste(reverse, (12,1))
    atlas.paste(front.crop((0,0,1,16)), (0,1)); atlas.paste(front.crop((9,0,10,16)), (11,1))
    atlas.paste(front.crop((0,0,10,1)), (1,0)); atlas.paste(front.crop((0,15,10,16)), (11,0))
    assert atlas.getchannel('A').histogram()[255] == 372
    atlas.save(OUT / (name + '.png'))
