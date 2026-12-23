"""Recorre el directorio de radios de Colombia.com y empareja sus logos con la base."""
import re,html
from urllib.parse import urljoin
from concurrent.futures import ThreadPoolExecutor
RAIZ='https://www.colombia.com/radio/'
def limpio(u): return re.sub(r'^https?://(www\.)?','',u.strip()).rstrip('/;').lower()
def ficha(h):
    """(nombre y ciudad, url del logo) de la página de una emisora, o None."""
    t=re.search(r'<title>\s*Escuchar (.+?) en vivo',h,re.I|re.S)
    if not t: return None
    titulo=html.unescape(t.group(1)).strip()
    imgs=[x for x in re.findall(r'<img[^>]+>',h) if 'cdn.colombia.com/canales/' in x]
    mia=[x for x in imgs if titulo.lower() in html.unescape(x).lower()] or imgs
    m=mia and re.search(r'https://cdn\.colombia\.com/canales/[^"\'\s?]+',mia[0])
    return (titulo,m.group()) if m else None
def recorrer(get,enlaces,norm,tope=2500):
    """Devuelve {enlace de audio o nombre+ciudad: url del logo}."""
    buscados={limpio(e):e for e in enlaces}
    vistos=set(); cola=[RAIZ+p for p in ('','ciudades/','regiones/','generos/','temas/')]; logos={}
    def bajar(u):
        try: return u,get(u).decode('utf-8','ignore')
        except Exception: return u,''
    with ThreadPoolExecutor(8) as ex:
        while cola and len(vistos)<tope:
            lote=cola[:64]; cola=cola[64:]; vistos.update(lote)
            for u,h in ex.map(bajar,lote):
                for href in re.findall(r'href="([^"#?]*/radio/[^"#?]+)"',h):
                    n=urljoin(u,href).replace(':443','')
                    if n.startswith(RAIZ) and 'registrar' not in n and n not in vistos and n not in cola: cola.append(n)
                f=ficha(h)
                if not f: continue
                logos['n:'+norm(f[0])]=f[1]
                for x in re.findall(r'https?://[^\s"\'<>]+',html.unescape(h)):
                    if limpio(x) in buscados: logos[buscados[limpio(x)]]=f[1]
    print(f'Colombia.com: {len(vistos)} páginas, {len(logos)} coincidencias posibles')
    return logos
