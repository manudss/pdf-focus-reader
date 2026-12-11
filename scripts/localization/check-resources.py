#!/usr/bin/env python3
"""Fail CI on missing French/English translations or inconsistent format arguments."""
from collections import Counter
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2] / 'app/src/main'

def strings(folder):
    elements = ET.parse(ROOT / 'res' / folder / 'strings.xml').getroot().findall('string')
    values = {e.attrib['name']: (e.text or '').strip('"') for e in elements}
    assert len(values) == len(elements), f'Duplicate keys in {folder}'
    assert all(values.values()), f'Empty translation in {folder}'
    return values

fr, en = map(strings, ('values-fr', 'values-en'))
assert strings('values') == fr, 'French fallback and explicit French resources must match'
assert fr.keys() == en.keys(), f'Missing keys: en={fr.keys()-en.keys()}, fr={en.keys()-fr.keys()}'
for key in fr:
    args = lambda s: Counter(re.findall(r'%(\d+)\$(?:\.\d+)?([dfs])', s))
    assert args(fr[key]) == args(en[key]), f'Format arguments differ for {key}'
for asset in (fr['demo_asset'], en['demo_asset']):
    assert (ROOT / 'assets' / asset).is_file(), f'Missing sample {asset}'
print(f'{len(fr)} matched French/English strings and two bundled sample files')
