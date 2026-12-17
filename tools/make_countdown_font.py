#!/usr/bin/env python3
"""Original seven-segment font: shape a forward virtual TextClock as a countdown.
Requires fontTools. All glyph outlines are generated here; no external font.
Run from the repo root: python tools/make_countdown_font.py
"""
from calendar import monthrange
from pathlib import Path
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.feaLib.builder import addOpenTypeFeaturesFromString

OUT = Path("app/src/main/res/font/lab_countdown.ttf")
GLYPHS = {}
METRICS = {}
CMAP = {}
DIGIT_WIDTH = 510
COLON_WIDTH = 230
# Hand-built bevelled seven-segment numerals, 740 units tall.
SEG = {
    'a': [(90,710),(130,750),(380,750),(420,710),(380,670),(130,670)],
    'g': [(90,375),(130,415),(380,415),(420,375),(380,335),(130,335)],
    'd': [(90,40),(130,80),(380,80),(420,40),(380,0),(130,0)],
    'f': [(50,425),(90,465),(90,655),(50,695),(10,655),(10,465)],
    'b': [(420,425),(460,465),(460,655),(420,695),(380,655),(380,465)],
    'e': [(50,90),(90,130),(90,320),(50,360),(10,320),(10,130)],
    'c': [(420,90),(460,130),(460,320),(420,360),(380,320),(380,130)],
}
DIG = ['abcdef','bc','abged','abgcd','fgbc','afgcd','afgecd','abc','abcdefg','abfgcd']
def draw_glyph(name, text="", code=None):
    pen = TTGlyphPen(None)
    x=0
    def poly(pts):
        pen.moveTo((pts[0][0]+x,pts[0][1]))
        for a,b in pts[1:]: pen.lineTo((a+x,b))
        pen.closePath()
    for ch in text:
        if ch.isdigit():
            for segment in DIG[int(ch)]: poly(SEG[segment])
            x+=DIGIT_WIDTH
        elif ch==':':
            for y in (180,490): poly([(72,y),(158,y),(158,y+86),(72,y+86)])
            x+=COLON_WIDTH
        elif ch=='!':
            poly([(80,170),(160,170),(160,730),(80,730)])
            poly([(80,0),(160,0),(160,80),(80,80)])
            x+=COLON_WIDTH
    GLYPHS[name]=pen.glyph()
    METRICS[name]=(x,GLYPHS[name].xMin if hasattr(GLYPHS[name],"xMin") else (10 if text and text[0].isdigit() else 0))
    if code is not None: CMAP[code]=name

draw_glyph('.notdef','!')
draw_glyph('space','',32)
for i in range(10): draw_glyph(f'd{i}',str(i),48+i)
# Map common decimal scripts to identical glyphs; widget forces LTR.
for zero in (0x660,0x6f0,0x966,0xff10):
    for i in range(10): CMAP[zero+i]=f'd{i}'
draw_glyph('hmark','!',ord('h'));draw_glyph('mmark','!',ord('m'))
for day in range(1,32):
    for prev in range(28,32):
        i=(day-1)*4+prev-28
        draw_glyph(f'dmark{i}','!',0x100+i)
for i in range(60): draw_glyph(f'smark{i}','!',0x180+i)
for i in range(4): draw_glyph(f'day{i}')
draw_glyph('dayInvalid')
for i in range(24): draw_glyph(f'H{i:02}','!')
for i in range(60): draw_glyph(f'M{i:02}','!')
for i in range(60):
    for b in ('N','B'):
        draw_glyph(f'S{b}{i:02}',f'{i:02}')
        draw_glyph(f'M{b}{i:02}',f'{i:02}:')
for i in range(73): draw_glyph(f'OH{i:02}',f'{i:02}:')

def pair(i): return f'd{i//10} d{i%10}'
def cls(name, names): return f'@{name} = [{" ".join(names)}];'
def N(prefix, lim): return [f'{prefix}{i:02}' for i in range(lim)]
f=['languagesystem DFLT dflt;', 'languagesystem latn dflt;']
f += [cls('Hour',N('H',24)),cls('Min',N('M',60)),cls('SecN',N('SN',60)),cls('SecB',N('SB',60)),cls('SecAll',N('SN',60)+N('SB',60)),cls('MinN',N('MN',60)),cls('MinB',N('MB',60))]
# Pack date + target marker to an invisible count of days to target.
f+=['lookup PACK useExtension {']
for target in range(1,32):
    for prev in range(28,32):
        marker=f'dmark{(target-1)*4+prev-28}'
        days={target:'day0'}
        for d in range(1,4):
            actual=target-d
            if actual<=0: actual+=prev
            days[actual]=f'day{d}'
        for actual in range(1,32):
            f.append(f'  sub {pair(actual)} {marker} by {days.get(actual,"dayInvalid")};')
for i in range(24): f.append(f'  sub {pair(i)} hmark by H{i:02};')
for i in range(60): f.append(f'  sub {pair(i)} mmark by M{i:02};')
for s in range(60):
    for target in range(60):
        b='B' if s>target else 'N'
        f.append(f'  sub {pair(s)} smark{target} by S{b}{(target-s)%60:02};')
f+=['} PACK;']
# On/after target virtual day clamp stale rows to zero; only 00:00:ss before
# a non-minute-aligned target is still valid. Invalid date also renders zero.
f+=['lookup CLAMPSEC {',
    "  ignore sub day0 H00 M00 @SecN';",
    "  sub [day0 dayInvalid] @Hour @Min @SecAll' by SN00;",
    '} CLAMPSEC;',
    'lookup CLAMPMIN {', "  sub [day0 dayInvalid] @Hour @Min' by M00;", '} CLAMPMIN;',
    'lookup CLAMPHOUR {', "  sub [day0 dayInvalid] @Hour' by H00;", '} CLAMPHOUR;']
# Minutes borrow from hours whenever m+borrow_in > 0.
f += [cls('MinWithBorrow',[f'MB{59-i:02}' for i in range(60)]),
      cls('MinNoSecBorrow',['MN00']+[f'MB{60-i:02}' for i in range(1,60)]),
      'lookup MINUTE {', "  sub @Min' @SecB by @MinWithBorrow;", '} MINUTE;', 'lookup MINUTEDEFAULT {', '  sub @Min by @MinNoSecBorrow;', '} MINUTEDEFAULT;']
# Contextual hour mapping must occur *after* minutes are resolved.
for d in range(1,4):
    f += [cls(f'H{d}No',[f'OH{24*d-i:02}' for i in range(24)]),
          cls(f'H{d}Borrow',[f'OH{24*d-i-1:02}' for i in range(24)])]
f+=['lookup HOURS {']
for d in range(1,4):
    f += [f"  sub day{d} @Hour' @MinN by @H{d}No;",f"  sub day{d} @Hour' @MinB by @H{d}Borrow;"]
f += ['} HOURS;','lookup HOURDEFAULT {','  sub @Hour by OH00;','} HOURDEFAULT;',
      'feature rlig { lookup PACK; lookup CLAMPSEC; lookup CLAMPMIN; lookup CLAMPHOUR; lookup MINUTE; lookup MINUTEDEFAULT; lookup HOURS; lookup HOURDEFAULT; } rlig;']
fb=FontBuilder(1000,isTTF=True)
fb.setupGlyphOrder(list(GLYPHS));fb.setupCharacterMap(CMAP);fb.setupGlyf(GLYPHS)
# Recalculate left side bearings from actual outlines to avoid shifted glyphs.
for name,g in GLYPHS.items():
    g.recalcBounds(fb.font['glyf'])
    METRICS[name]=(METRICS[name][0],getattr(g,'xMin',0))
fb.setupHorizontalMetrics(METRICS);fb.setupHorizontalHeader(ascent=800,descent=-120)
fb.setupNameTable({'familyName':'Priyom Countdown','styleName':'Regular','uniqueFontIdentifier':'PriyomCountdown-LAB10','fullName':'Priyom Countdown Regular','psName':'PriyomCountdown-Regular','version':'Version 1.0'})
fb.setupOS2(sTypoAscender=800,sTypoDescender=-120,usWinAscent=800,usWinDescent=120)
fb.setupPost()
addOpenTypeFeaturesFromString(fb.font,'\n'.join(f))
OUT.parent.mkdir(parents=True,exist_ok=True)
fb.save(OUT)
print(f'{OUT}: {OUT.stat().st_size} bytes')
