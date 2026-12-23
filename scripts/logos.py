"""Se ejecuta en GitHub: busca el logo de cada emisora y lo guarda dentro de la app."""
import time,urllib.error,json,re,io,os,sys,hashlib,unicodedata,functools,urllib.request
from urllib.parse import urljoin,urlparse,quote
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
OUT='app/src/main/assets/logos'
DIRECTORIOS=re.compile(r'zeno\.fm|onlineradiobox|radio\.garden|streema|tunein|facebook|instagram|google|mytuner|emisora\.org|colombia\.com/|asenred|streaminghd')
def get(u):
    r=urllib.request.Request(u,headers={'User-Agent':'Mozilla/5.0 RadioCO'})
    for intento in range(3):
        try:
            with urllib.request.urlopen(r,timeout=15) as x: return x.read(4_000_000)
        except urllib.error.HTTPError as e:
            if e.code not in (408,429,500,502,503,504) or intento==2: raise
        except TimeoutError:
            if intento==2: raise
        time.sleep(3*(intento+1))
def norm(s): return re.sub(r'[^a-z0-9]','',unicodedata.normalize('NFD',s.lower()).encode('ascii','ignore').decode())
def base(s):
    s=unicodedata.normalize('NFD',s.lower()).encode('ascii','ignore').decode()
    return norm(re.sub(r'\b(radio|emisora|estereo|stereo|fm|am|online|la|el)\b|\d+\.\d','',s))
@functools.lru_cache(maxsize=None)
def imagen(u):
    try:
        im=Image.open(io.BytesIO(get(u)));
        if im.width<48 or im.width>im.height*4: return None
        im=im.convert('RGBA'); im.thumbnail((160,160))
        lienzo=Image.new('RGBA',(max(im.size),)*2,'white')
        lienzo.alpha_composite(im,((lienzo.width-im.width)//2,(lienzo.height-im.height)//2))
        o=io.BytesIO(); lienzo.save(o,'PNG',optimize=True); return o.getvalue()
    except Exception: return None
@functools.lru_cache(maxsize=None)
def de_la_web(w):
    lista=[]
    try:
        h=get(w).decode('utf-8','ignore')
        for patron in (r'<link[^>]+apple-touch-icon[^>]*>',r'<meta[^>]+og:image"[^>]*>',r'<link[^>]+rel=["\'](?:shortcut )?icon[^>]*>'):
            m=re.search(patron,h,re.I); x=m and re.search(r'(?:href|content)=["\']([^"\']+)',m.group(),re.I)
            if x: lista.append(urljoin(w,x.group(1).replace('&amp;','&')))
    except Exception: pass
    lista.append('https://www.google.com/s2/favicons?sz=128&domain_url='+quote(w,safe=''))
    return lista
api={}
try:
    for x in json.loads(get('https://all.api.radio-browser.info/json/stations/bycountrycodeexact/CO')):
        v=x.get('favicon','')
        if v.startswith('http'):
            for k in (x.get('url'),x.get('url_resolved'),norm(x.get('name','')),'~'+base(x.get('name',''))):
                if k and k!='~': api.setdefault(k,v)
except Exception as e: print('radio-browser no respondió:',e)
# Cadenas conocidas: nombre, texto en su web de la base, términos a buscar y dominios propios
MARCAS=[('blu radio','bluradio','Blu Radio',['bluradio.com']),('mix','mixradio','Mix Radio',['mixradio.co']),
 ('la mega','rcnradio','La Mega',['lamega.com.co']),('la fm','rcnradio','La FM',['lafm.com.co']),('radio 1','rcnradio','Radio Uno',['radiouno.com.co']),
 ('el sol','rcnradio','El Sol',[]),('tropicana','tropicanafm','Tropicana',['tropicanafm.com']),('olimpica','olimpicastereo','Olimpica Stereo',['olimpicastereo.com.co']),
 ('caracol','caracol.com','Caracol Radio',['caracol.com.co']),('candela','candela','Candela Estereo',['candelaestereo.com']),('besame','besame','Besame',['besame.fm']),
 ('los 40','los40','Los 40',['los40.com.co']),('w radio','wradio','W Radio',['wradio.com.co']),('radioacktiva','radioacktiva','Radioacktiva',['radioacktiva.com']),
 ('la kalle','kalle','La Kalle',['lakalle.bluradio.com']),('oxigeno','','Oxigeno',['oxigeno.fm']),('vibra','vibra.fm','Vibra',['vibra.fm'])]
@functools.lru_cache(maxsize=None)
def de_marca(termino,dominios):
    t=norm(termino)
    try:  # icono de la app oficial
        for a in json.loads(get('https://itunes.apple.com/search?country=co&entity=software&limit=10&term='+quote(termino)))['results']:
            if norm(a['trackName']).startswith(t):
                d=imagen(a['artworkUrl512'])
                if d: return d
    except Exception: pass
    try:  # Wikipedia en español
        q=json.loads(get('https://es.wikipedia.org/w/api.php?action=query&format=json&generator=search&gsrlimit=5&prop=pageimages&piprop=thumbnail&pithumbsize=250&pilicense=any&gsrsearch='+quote(termino+' emisora Colombia')))
        for pg in q['query']['pages'].values():
            if norm(pg['title']).startswith(t) and 'thumbnail' in pg:
                d=imagen(pg['thumbnail']['source'])
                if d: return d
    except Exception: pass
    for dom in dominios:
        for u in [f'https://{dom}/apple-touch-icon.png']+de_la_web(f'https://{dom}/'):
            d=imagen(u)
            if d: return d
sys.path.insert(0,os.path.dirname(__file__))
from colombiacom import recorrer
col=recorrer(get,[x['s'] for x in json.load(open('app/src/main/assets/emisoras.json',encoding='utf-8'))],norm)
def de_directorio(s):
    ciudad=s.get('i','').split(' - ')[0]
    for k in (s['s'],'n:'+norm(s['n']+ciudad)):
        if k in col:
            d=imagen(col[k])
            if d: return d
def uno(s):
    d=de_directorio(s)   # logo publicado para este mismo enlace o nombre y ciudad
    if d: return s,d
    plano=unicodedata.normalize('NFD',s['n'].lower()).encode('ascii','ignore').decode()
    for nombre,web,termino,dominios in MARCAS:
        if re.match(re.escape(nombre)+r'\b',plano) and web in s.get('w',''):
            d=de_marca(termino,tuple(dominios))
            if d: return s,d
    candidatos=[api.get(s['s']),api.get(norm(s['n']))]
    if len(base(s['n']))>3: candidatos.append(api.get('~'+base(s['n'])))
    for u in filter(None,candidatos):
        d=imagen(u)
        if d: return s,d
    w=s.get('w','')
    if w.startswith('http') and not DIRECTORIOS.search(w):
        for u in de_la_web(w):
            d=imagen(u)
            if d: return s,d
    return s,None
os.makedirs(OUT,exist_ok=True)
emisoras=json.load(open('app/src/main/assets/emisoras.json',encoding='utf-8'))
if len(sys.argv)>1: emisoras=emisoras[:int(sys.argv[1])]
def archivo(s): return f"{OUT}/{hashlib.md5(s['s'].encode()).hexdigest()}"
pendientes=[s for s in emisoras if not os.path.exists(archivo(s))]
print(f'Ya guardados de antes: {len(emisoras)-len(pendientes)}')
inicio=time.time()
for vuelta,hilos in enumerate((16,6,3),1):
    if not pendientes or (vuelta>1 and time.time()-inicio>2400): break
    imagen.cache_clear(); de_la_web.cache_clear(); de_marca.cache_clear()   # olvida los fallos anteriores
    quedan=[]
    with ThreadPoolExecutor(hilos) as ex:
        for s,d in ex.map(uno,pendientes):
            if d: open(archivo(s),'wb').write(d)
            else: quedan.append(s)
    print(f'Vuelta {vuelta}: {len(pendientes)-len(quedan)} logos nuevos, faltan {len(quedan)}')
    pendientes=quedan
faltan=[f"{s['n']} | {s['i']}" for s in pendientes]
resumen=f"Con logo: {len(emisoras)-len(faltan)} de {len(emisoras)}"
open('sin_logo.txt','w',encoding='utf-8').write(resumen+'\n'+'\n'.join(faltan)); print(resumen)
