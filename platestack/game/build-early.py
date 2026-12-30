import base64, io, struct, zlib
from PIL import Image

U = '/mnt/user-data/uploads/'


def strip_png(path):
    """Drop ancillary chunks PIL chokes on (keeps IHDR/IDAT/IEND/PLTE/tRNS)."""
    f = open(path, 'rb').read()
    out, i = [f[:8]], 8
    while i < len(f):
        n, t = struct.unpack('>I4s', f[i:i + 8])
        if t in (b'IHDR', b'IDAT', b'IEND', b'PLTE', b'tRNS'):
            out.append(f[i:i + 12 + n])
        i += 12 + n
    return b''.join(out)


def uri(im, fmt, mime, **kw):
    b = io.BytesIO()
    im.save(b, fmt, **kw)
    print(fmt, im.size, len(b.getvalue()) // 1024, 'KB')
    return 'data:%s;base64,%s' % (mime, base64.b64encode(b.getvalue()).decode())


bg = Image.open(U + 'fac4b1ef-image.jpg').convert('RGB').resize((1080, 1935), Image.LANCZOS)
title = Image.open(U + 'e3c01fe1-image.jpg').convert('RGB').resize((900, 1612), Image.LANCZOS)
plate = Image.open(io.BytesIO(strip_png(U + 'cfd87bc5-image.png'))).convert('RGBA')
print('plate alpha', plate.getchannel('A').getextrema(), plate.size, 'corner', plate.getpixel((3, 3)))
box = plate.getchannel('A').point(lambda v: 255 if v > 16 else 0).getbbox()
print('bbox', box)
plate = plate.crop(box).resize((460, 460), Image.LANCZOS)
plate.save('chk/plate.png')

html = open('template.html').read()
html = html.replace('{{BG}}', uri(bg, 'JPEG', 'image/jpeg', quality=80, optimize=True))
html = html.replace('{{TITLE}}', uri(title, 'JPEG', 'image/jpeg', quality=76, optimize=True))
html = html.replace('{{PLATE}}', uri(plate, 'WEBP', 'image/webp', quality=92, method=6))
open('Platestack.html', 'w').write(html)
print('total', len(html) // 1024, 'KB')
