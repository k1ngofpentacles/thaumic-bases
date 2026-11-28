"""One-off: copies the lines of Thaumic Bases' en_US.lang (CC BY 3.0, Modbder) this module uses into tools/original/en_US.lang.
Run from the module root: python -I tools/original/extract.py"""
import re
SRC = '../../reference/src/ThaumicBases-1.3.1710.4/assets/thaumicbases/lang/en_US.lang'
KEEP = re.compile(r'^(tc\.research_category\.THAUMICBASES|tile\.tobacco\.name|item\.resourcetobacco_leaves\.name|item\.greatwoodPipe\.name|'
                  r'item\.silverwoodPipe\.name|item\.tobacco\.|item\.tobaccoSeeds\.name|item\.mortar\.name|item\.tb\.bracelet\.|'
                  r'tc\.research_(name|text)\.TB\.Bracelet\.|tb\.rec\.bracelet\.|'
                  r'tc\.research_(name|text)\.TB\.(Tobacco|SilverwoodPipe)|tb\.rec\.(tobacco|etobacco|wtobacco|atobacco|mtobacco|witobacco|'
                  r'ttobacco|stobacco|satobacco|silverPipe)\.)')
out = []
for line in open(SRC, encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and KEEP.match(line):
        out.append(line)
open('tools/original/en_US.lang', 'w', encoding='utf-8', newline='\n').write('\n'.join(out) + '\n')
print(len(out), 'lines')
