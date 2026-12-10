"""Render the EC pixel and HD capes into Minecraft's 64:32 UV layout."""
from pathlib import Path
from math import cos, pi
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'common/src/main/resources/assets/easyclient/capes'
INK, PLUM, VIOLET, LILAC, MINT = '#191628', '#342943', '#8B5CF6', '#BFA5FF', '#72F4D6'


def pixel_face():
    palette = dict(zip('.:vLm', (INK, PLUM, VIOLET, LILAC, MINT)))
    rows = ['::......::', '.::....::.', '..::::::..', '..........',
            '...LLLLLL.', '..vL......', '..v.......', '..v.mmmm..',
            '..v.......', '..vL......', '...LLLLL..', '..........',
            'v........v', ':vv....vv:', ':::vvvv:::', '::::mm::::']
    im = Image.new('RGB', (10, 16)); d = ImageDraw.Draw(im)
    for y, row in enumerate(rows):
        for x, col in enumerate(row):
            d.point((x, y), fill=palette[col])
    return im


def hd_face():
    w, h = 320, 512
    im = Image.new('RGB', (w, h)); pix = im.load()
    for y in range(h):
        for x in range(w):
            fold = 4*cos(2*pi*x/94 + y/420) + ((x+y)%5 == 0)*2
            pix[x,y] = tuple(round(v + fold + y/h*d) for v,d in [(27,8),(23,3),(43,14)])
    d = ImageDraw.Draw(im)
    for y, color, width in [(12,PLUM,10),(24,'#544364',2),(411,'#4e3a65',3),(428,VIOLET,12),(445,LILAC,2)]:
        d.line([(0,y),(160,y+48),(319,y)],fill=color,width=width)
    # Faceted monogram, sampled from the editable brand master rather than upscaling pixels.
    icon = Image.open(ROOT/'common/src/main/resources/assets/easyclient/icon.png').convert('RGBA')
    mark = icon.crop((100,104,417,406)); mp = mark.load()
    for y in range(mark.height):
        for x in range(mark.width):
            if mp[x,y][:3] == (23,21,38): mp[x,y]=(0,0,0,0)
    mark.thumbnail((211,203),Image.Resampling.LANCZOS)
    im.paste(mark,((w-mark.width)//2,148),mark)
    for x in (11,308):
        for y in range(49,h-15,12): d.line((x,y,x,y+5), fill='#645477',width=2)
    d.polygon([(143,489),(177,489),(168,498),(134,498)],fill=MINT)
    return im


def atlas(face, scale):
    im = Image.new('RGBA',(64*scale,32*scale)); w,h=face.size
    # Large cape panels, side bindings, shoulder and hem; the unused atlas stays clear.
    for x in (1,12): im.paste(face,(x*scale,scale))
    for x, src in ((0,0),(11,w-1)):
        im.paste(face.crop((src,0,src+1,h)).resize((scale,h)),(x*scale,scale))
    for x,y in ((1,0),(11,h-1)):
        im.paste(face.crop((0,y,w,y+1)).resize((w,scale)),(x*scale,0))
    return im


if __name__ == '__main__':
    px, hd = pixel_face(), hd_face()
    atlas(px,1).save(OUT/'easyclient.png')
    atlas(hd,32).save(OUT/'easyclient_hd.png')
    preview = Image.new('RGB',(688,544),'#100e19')
    preview.paste(px.resize(hd.size,Image.Resampling.NEAREST),(16,16)); preview.paste(hd,(352,16))
    preview.save(ROOT/'branding/easyclient-capes.png')
