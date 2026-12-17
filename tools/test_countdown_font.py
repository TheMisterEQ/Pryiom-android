#!/usr/bin/env python3
"""Exhaustive real HarfBuzz shaping tests, not just countdown arithmetic.
Requires fontTools and system libharfbuzz (Linux).
"""
import ctypes as C
from ctypes.util import find_library
from datetime import datetime, timezone, timedelta
from calendar import monthrange
from fontTools.ttLib import TTFont
from pathlib import Path
P=Path('app/src/main/res/font/lab_countdown.ttf')
names=TTFont(P).getGlyphOrder()
hb=C.CDLL(find_library('harfbuzz'))
ptr=C.c_void_p
def bind(name, result, *args):
    f=getattr(hb,name); f.restype=result; f.argtypes=args
    return f
blob_create=bind('hb_blob_create_from_file',ptr,C.c_char_p)
face_create=bind('hb_face_create',ptr,ptr,C.c_uint)
font_create=bind('hb_font_create',ptr,ptr)
ot_funcs=bind('hb_ot_font_set_funcs',None,ptr)
buffer_create=bind('hb_buffer_create',ptr)
buffer_destroy=bind('hb_buffer_destroy',None,ptr)
add=bind('hb_buffer_add_utf8',None,ptr,C.c_char_p,C.c_int,C.c_uint,C.c_int)
guess=bind('hb_buffer_guess_segment_properties',None,ptr)
shape=bind('hb_shape',None,ptr,ptr,ptr,C.c_uint)
class Info(C.Structure):
    _fields_=[('codepoint',C.c_uint32),('mask',C.c_uint32),('cluster',C.c_uint32),('var1',C.c_uint32),('var2',C.c_uint32)]
get=bind('hb_buffer_get_glyph_infos',C.POINTER(Info),ptr,C.POINTER(C.c_uint))
font=font_create(face_create(blob_create(str(P).encode()),0)); ot_funcs(font)
def glyphs(s):
    b=buffer_create(); x=s.encode();add(b,x,len(x),0,len(x));guess(b);shape(font,b,None,0)
    n=C.c_uint();p=get(b,C.byref(n));r=[names[p[i].codepoint] for i in range(n.value)];buffer_destroy(b);return r
def render(s):
    ds,h,m,s=glyphs(s)
    assert ds.startswith('day') and h.startswith('OH') and m[:2] in ('MN','MB') and s[:2] in ('SN','SB'),(ds,h,m,s)
    return int(h[2:])*3600+int(m[2:])*60+int(s[2:])
def test(target, intervals):
    utc=target.astimezone(timezone.utc)
    off=-(utc.hour*60+utc.minute)
    if off < -720:off+=1440
    tz=timezone(timedelta(minutes=off))
    t=target.astimezone(tz)
    prev=t.replace(day=1)-timedelta(days=1)
    mark=chr(0x100+(t.day-1)*4+prev.day-28)
    sm=chr(0x180+t.second)
    for seconds in intervals:
        n=t-timedelta(seconds=seconds)
        raw=f"{n.day:02}{mark}{n.hour:02}h{n.minute:02}m{n.second:02}{sm}"
        out=render(raw)
        assert out==max(0,seconds), (target,seconds,raw,glyphs(raw),out)
    return len(intervals)
if __name__=='__main__':
    cases=[
        (datetime(2026,3,1,1,17,0,tzinfo=timezone.utc),range(0,259201)),
        (datetime(2024,3,1,22,17,43,tzinfo=timezone.utc),range(-5,86401)),
        (datetime(2026,1,1,0,0,59,tzinfo=timezone.utc),range(-5,259201,17)),
        (datetime(2026,12,17,14,30,0,tzinfo=timezone.utc),range(-5,259201,67)),
    ]
    n=sum(test(t,i) for t,i in cases)
    print(f'{n} HarfBuzz-rendered countdown cases passed')
