#!/usr/bin/env python3
"""Collect public Priyom number-station message tables; preserve source and uncertainty."""
import concurrent.futures as cf, re, time, datetime as dt, json, struct, zlib, hashlib, collections
from pathlib import Path
from urllib.parse import urljoin,urlsplit
from urllib.request import Request,urlopen
from bs4 import BeautifulSoup
BASE='https://priyom.org/number-stations/'
CATS=('english','german','slavic','other','morse','digital','operators')
ID=re.compile(r'^(?:[A-Z][A-Z0-9]*\d[A-Z0-9]*|X[A-Z]{1,3})$',re.I)
MONTH=r'January|February|March|April|May|June|July|August|September|October|November|December|Jan|Feb|Mar|Apr|Jun|Jul|Aug|Sep|Oct|Nov|Dec'
DATE=re.compile(r'\b(?:('+MONTH+r')\s+(\d{1,2})(?:st|nd|rd|th)?[,\s]+((?:19|20)\d{2})|(\d{1,2})\s+('+MONTH+r')[,\s]+((?:19|20)\d{2})|((?:19|20)\d{2})[-/](\d{2})[-/](\d{2}))\b',re.I)
TIME=re.compile(r'(?<!\d)([01]?\d|2[0-3]):([0-5]\d)(?::([0-5]\d))?(?!\d)')
FREQ=re.compile(r'\b(\d{3,6}(?:\.\d+)?)\s*kHz\b',re.I)
GROUPS=re.compile(r'(?m)(?:^|\s)\d{3,8}(?:\s+\d{3,8}){2,}(?:\s|$)')
errors={}; seen=set(); catalogue={}; modes={}; coverage={}; rows=[]; omitted=collections.Counter()
def clean(s):return re.sub(r'\s+',' ',s).strip()
def txt(node):
    if node is None:return ''
    return node.get_text('\n',strip=True).replace('\xa0',' ')
def path(url):return urlsplit(url).path.rstrip('/')
def fetch(url):
    try:
        time.sleep(.15)
        with urlopen(Request(url,headers={'User-Agent':'Priyom archive personal research exporter/1.0','Accept':'text/html'}),timeout=12) as res:
            return BeautifulSoup(res.read(8*1024*1024),'html.parser')
    except Exception as e:
        errors[url]=str(e);return None
def batch(urls):
    urls=sorted(set(urls)-seen);seen.update(urls)
    with cf.ThreadPoolExecutor(max_workers=6) as pool:
        for u,s in zip(urls,pool.map(fetch,urls)):yield u,s
def links(s,u):
    for a in s.select('a[href]'):
        v=urljoin(u,a['href']);p=urlsplit(v)
        if p.hostname=='priyom.org' and p.path.startswith('/number-stations/') and not p.query and not re.search(r'\.[a-z0-9]{2,5}$',p.path,re.I):
            yield v.split('#')[0].rstrip('/'),clean(a.get_text(' ',strip=True))
def grid(table):
    spans={}
    for tr in table.find_all('tr'):
        row={k:v[0] for k,v in spans.items()}
        spans={k:(v[0],v[1]-1) for k,v in spans.items() if v[1]>1}
        col=0
        for c in tr.find_all(['td','th'],recursive=False):
            while col in row:col+=1
            try:cs=max(1,min(32,int(c.get('colspan',1))));rs=max(1,min(300,int(c.get('rowspan',1))))
            except ValueError:cs=rs=1
            for j in range(cs):
                row[col+j]=c
                if rs>1:spans[col+j]=(c,rs-1)
            col+=cs
        if row:yield [row.get(k) for k in range(max(row)+1)]
def dates(s):
    out=[]
    for m in DATE.finditer(s):
        try:
            a,b,c,d,e,f,g,h,i=m.groups()
            if g:day=dt.date(int(g),int(h),int(i))
            else:day=dt.date(int(c or f),dt.datetime.strptime((a or e)[:3].title(),'%b').month,int(b or d))
            out.append((day,m.start(),m.end()))
        except ValueError:pass
    return out
def country(s):
    s=clean(s).rstrip('* ').replace('Czech Republic','Czechia')
    return '' if s in ('','^','-','?','Unknown') else s
roots={}
for u,s in batch(BASE+c for c in CATS):
    if s is None:continue
    for table in s.find_all('table'):
        ci=None;previous=''
        for rr in grid(table):
            rrtext=[clean(txt(x)) for x in rr]
            if rrtext and rrtext[0].lower()=='id' and 'Country' in rrtext:
                ci=rrtext.index('Country');previous='';continue
            if ci is None or len(rr)<=ci:continue
            co=country(rrtext[ci]);co=previous if rrtext[ci]=='^' else co;previous=co
            for a in rr[0].select('a[href]') if rr[0] else []:
                station=clean(a.get_text(' ',strip=True)).upper()
                if ID.fullmatch(station):
                    v=urljoin(u,a['href']).split('#')[0].rstrip('/')
                    if v.startswith(BASE):roots.setdefault(v,[]).append(station);catalogue[station]=co
    for v,label in links(s,u):
        parts=path(v).split('/')
        if len(parts)==4 and parts[2] in CATS[:-1] and ID.fullmatch(label):
            roots.setdefault(v,[]).append(label.upper());catalogue.setdefault(label.upper(),'')
print('Station catalogue roots:',len(roots),'IDs:',len(catalogue),flush=True)
def metadata(s,ids):
    mode=''
    for table in s.find_all('table'):
        for rr in grid(table):
            vals=[clean(txt(x)) for x in rr]
            if len(vals)<2:continue
            if vals[0].lower()=='emission mode':mode=vals[1]
    for station in ids:
        if mode:modes[station]=mode
def extract(u,s,ids):
    if len(set(ids))!=1:
        omitted['ambiguous station page']+=1;return 0
    station=ids[0];n=0
    for ti,table in enumerate(s.find_all('table')):
        headers=None;lastdate='';seen_rows=set()
        for ri,rr in enumerate(grid(table)):
            vals=[txt(x) for x in rr]; flat=[clean(x).lower() for x in vals]
            di=next((i for i,x in enumerate(flat) if x in ('date','date / time','date/time','date and time','date (utc)','day/date')),None)
            mi=next((i for i,x in enumerate(flat) if x in ('message','messages','text','transcript','transcription','message / remarks','message/remarks','message content','traffic','message text')),None)
            if di is not None and mi is not None:headers=(di,mi,flat);lastdate='';continue
            if headers is None:continue
            di,mi,hh=headers
            if len(vals)<=max(di,mi) or rr[di] is rr[mi]:continue
            dateval=vals[di];body=vals[mi].strip()
            if not dateval and lastdate:dateval=lastdate
            elif dates(dateval):lastdate=dateval
            ds=dates(dateval)
            if not ds or not body:
                if body:omitted['no full date or empty message']+=1
                continue
            # Retain message rows, not schedule-change commentary or monthly summaries.
            if not (GROUPS.search(body) or re.search(r'\b(?:null message|zero message|no traffic)\b',body,re.I) or re.search(r'(?m)^\s*\d{2,5}\s*/\s*\d{1,4}\b',body)):
                omitted['non-numeric or unrecognized log row']+=1;continue
            if re.search(r'only (?:zero|null) messages were sent this month',body,re.I):continue
            extra=[(hh[i] if i<len(hh) else 'column '+str(i),v) for i,v in enumerate(vals) if i not in (di,mi) and v and rr[i] not in (rr[di],rr[mi])]
            timecols=[v for h,v in extra if h in ('utc','time','time (utc)','utc time','start','start time')]
            freqcols=[v for h,v in extra if 'freq' in h or h=='khz']
            modecols=[v for h,v in extra if h in ('mode','emission mode')]
            tf=FREQ.findall('\n'.join([dateval]+freqcols))
            if not tf and len(freqcols)==1 and re.fullmatch(r'\d{3,6}(?:\.\d+)?',clean(freqcols[0])):tf=[clean(freqcols[0])]
            freq=float(tf[0]) if len(set(tf))==1 else 0.0
            if not freq:
                # A uniquely labelled frequency in the row itself is usable; don't borrow a current schedule.
                ff=FREQ.findall(body)
                if len(set(ff))==1:freq=float(ff[0])
            mode=clean(modecols[0]) if modecols else modes.get(station,'-')
            if not mode:mode='-'
            target=gc=''
            h=re.match(r'^\s*(\d{2,5})\s*/\s*(\d{1,9})(?:\s|$)',body)
            if h:target,gc=h.groups()
            elif station in ('M12','E07','V07'):
                h=re.match(r'^\s*(\d{3})\s+1\s+\d{3,4}\s+(\d{1,3})(?:\s|$)',body)
                if h:target,gc=h.groups()
            else:
                h=re.search(r'(?im)^\s*(?:unit\s+id|target|recipient|id)\s*:\s*(\d+)\s*$',body)
                j=re.search(r'(?im)^\s*(?:group count|gc)\s*:\s*(\d{1,9})\s*$',body)
                if h:target=h.group(1)
                if j:gc=j.group(1)
            for i,(day,a,b) in enumerate(ds):
                after=dateval[b:ds[i+1][1] if i+1<len(ds) else len(dateval)]
                times=list(TIME.finditer(after+' '+ ' '.join(timecols)))
                # One record per explicit time, otherwise date-only placeholder.
                if not times:times=[None]
                for tm in times:
                    hour,minute,second=(int(tm[1]),int(tm[2]),int(tm[3] or 0)) if tm else (0,0,0)
                    stamp=int(dt.datetime.combine(day,dt.time(hour,minute,second),dt.timezone.utc).timestamp()*1000)
                    if stamp>int(dt.datetime.now(dt.timezone.utc).timestamp()*1000):continue
                    notes=[]
                    if not tm:notes.append('UTC time unknown; 00:00 is a date-only placeholder.')
                    if not freq:notes.append('Frequency unknown (app displays Search).')
                    if not gc:notes.append('Group count not unambiguously specified.')
                    if not target:notes.append('Target not unambiguously specified.')
                    provenance='Source: '+u+'\nPriyom.org • CC BY-NC-SA 4.0 • converted archive entry\nOriginal date: '+dateval
                    message=body+'\n\n'+provenance
                    if extra:message+='\n'+'\n'.join(h+': '+v for h,v in extra)
                    if notes:message+='\n'+'\n'.join(notes)
                    key=(station,stamp,freq,mode,target,gc,body)
                    if key in seen_rows:continue
                    seen_rows.add(key)
                    eid='priyom-log:'+hashlib.sha256(repr(key).encode()).hexdigest()[:32]
                    desc=provenance
                    rows.append((stamp,freq,eid,station,mode,desc,catalogue.get(station,''),target,gc,message));n+=1
    return n
front={}
for u,s in batch(roots):
    if s is None:continue
    ids=sorted(set(roots[u]));metadata(s,ids);coverage[u]=extract(u,s,ids)
    for v,label in links(s,u):
        if path(v).startswith(path(u)+'/') and not re.search(r'/(schedule|history|message-formats|ids-used)$',path(v)):
            front[v]=(u,ids)
print('Activity pages:',len(front),flush=True)
for depth in range(3):
    nextfront={}
    for u,s in batch(front):
        if s is None:continue
        root,ids=front[u];coverage[u]=extract(u,s,ids)
        for v,label in links(s,u):
            if path(v).startswith(path(root)+'/') and v not in seen and not re.search(r'/(schedule|history|message-formats|ids-used)$',path(v)):nextfront[v]=(root,ids)
    print('Depth',depth+1,'pages checked',len(seen),'entries',len(rows),'next',len(nextfront),flush=True)
    front=nextfront
    if not front:break
# Deduplicate by source-derived ID; stable sort.
uniq={}
for row in rows:uniq.setdefault(row[2],row)
rows=sorted(uniq.values(),key=lambda x:(-x[0],x[3],x[2]))
out=Path('archive-output');out.mkdir(exist_ok=True)
def encode(part):
    buf=bytearray(struct.pack('>Qii',0x505249594f4d4152,1,len(part)))
    for stamp,freq,*fields in part:
        buf.extend(struct.pack('>qd',stamp,freq))
        for field in fields:
            v=field.encode('utf-8')
            if len(v)>4*1024*1024:raise ValueError('oversized field')
            buf.extend(struct.pack('>i',len(v)));buf.extend(v)
    buf.extend(struct.pack('>Q',zlib.crc32(buf)&0xffffffff))
    return buf
assert rows,'No archive rows were obtained'
# Keep below importer limits.
parts=[];part=[];size=24
for row in rows:
    n=16+sum(4+len(v.encode()) for v in row[2:])
    if part and (len(part)>=100000 or size+n>48*1024*1024):parts.append(part);part=[];size=24
    part.append(row);size+=n
if part:parts.append(part)
for i,part in enumerate(parts,1):
    buf=encode(part);name='Priyom-public-archive'+(f'-{i:02}' if len(parts)>1 else '')+'.priyom';(out/name).write_bytes(buf)
    assert zlib.crc32(buf[:-8])==struct.unpack('>Q',buf[-8:])[0]
    print('FILE',name,len(part),len(buf),hashlib.sha256(buf).hexdigest(),flush=True)
counts=collections.Counter(r[3] for r in rows)
report={'scope':'Priyom number-station catalogue; public dated numeric message tables, best effort, not audio/PDF/private logs','source':'https://priyom.org/number-stations','license':'CC BY-NC-SA 4.0 https://creativecommons.org/licenses/by-nc-sa/4.0/','records':len(rows),'station_counts':dict(sorted(counts.items())),'catalogue_ids':sorted(catalogue),'missing_stations':sorted(set(catalogue)-counts.keys()),'pages_attempted':len(seen),'pages_with_records':{k:v for k,v in coverage.items() if v},'errors':errors,'omitted':dict(omitted),'unknown_frequency':sum(r[1]==0 for r in rows),'unknown_utc_time':sum('UTC time unknown;' in r[-1] for r in rows),'unknown_target':sum(not r[7] for r in rows),'unknown_gc':sum(not r[8] for r in rows),'earliest_date':dt.datetime.fromtimestamp(min(r[0] for r in rows)/1000,dt.timezone.utc).isoformat(),'latest_date':dt.datetime.fromtimestamp(max(r[0] for r in rows)/1000,dt.timezone.utc).isoformat()}
(out/'coverage.json').write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding='utf-8')
(out/'README.txt').write_text('Priyom.org public number-station message logs, converted to Priyom Android backup format v1. CC BY-NC-SA 4.0. Source: https://priyom.org/number-stations . License: https://creativecommons.org/licenses/by-nc-sa/4.0/ . Import all .priyom parts individually. Date-only records use 00:00 as a placeholder, unknown frequencies display Search, ambiguous Target/GC are blank. Source URL and uncertainties in each Message. coverage.json lists coverage, errors and omissions; not a complete archive of audio or every possible log. No app modifications.\\n',encoding='utf-8')
print('SUMMARY',json.dumps({k:v for k,v in report.items() if k not in ('catalogue_ids','pages_with_records','errors')},ensure_ascii=False),flush=True)
print('ERROR COUNT',len(errors),flush=True)
