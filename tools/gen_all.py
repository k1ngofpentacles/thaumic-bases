#!/usr/bin/env python3
"""Run every generator (run from the module root: python -I tools/gen_all.py): the research category, then each gen_b*.py, then lang.

Add new gen_bN_*.py generators to NAMES before gen_lang.py (gen_u1.py runs after it: it patches en_us.json); they `from genlib import *`.
"""
import os
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# Lane call (2026-11-28, kept): the original tab (TB's THAUMICBASES) had no research formula; the host requires one. Herba and humanus
# are the aspects of the tobacco entry, cognitio and praecantatio the study and the magic; the amounts follow the scale of the
# host's other tabs (30 / 10 / 10 / 5). Change here, in this one place, when the lane decides.
FORMULA = [('herba', 20), ('humanus', 10), ('cognitio', 10), ('praecantatio', 5)]

# Index 23: after Gadomancy (22). The tab shows once the host crucible entry (the original's TB.CRUCIBLE chain root) is known.
w(f'data/{NS}/thaumaturge/research_category/thaumicbases.json', {
    'background': f'{NS}:textures/researchback.png',
    'overlay_background': f'{T}:textures/gui/gui_research_back_over.png',
    'icon': f'{NS}:textures/category.png',
    'index': 23,
    'required_research': f'{T}:base_alchemy',
    'formula': [{'aspect': f'{T}:{a}', 'amount': n} for a, n in FORMULA],
})

HERE = os.path.dirname(os.path.abspath(__file__))
NAMES = ['gen_b1.py', 'gen_b2.py', 'gen_b3.py', 'gen_b4.py', 'gen_b5.py', 'gen_b5b.py', 'gen_b6.py', 'gen_b7.py', 'gen_b8.py', 'gen_b9.py', 'gen_b10.py', 'gen_b10b.py', 'gen_b11.py', 'gen_b11b.py', 'gen_b12b.py', 'gen_lang.py', 'gen_u1.py', 'gen_u3.py']
for name in NAMES:
    print('==', name, flush=True)
    rc = subprocess.run([sys.executable, '-I', os.path.join(HERE, name)]).returncode
    if rc != 0:
        sys.exit(f'{name} failed with exit code {rc}')
print('thaumicbases generators done')
