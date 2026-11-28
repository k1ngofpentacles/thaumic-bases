"""One-off: copies the lines of Thaumic Bases' en_US.lang (CC BY 3.0, Modbder) this module uses into tools/original/en_US.lang (1.3.1710.4)
and tools/original/en_US_tb18.lang (the four Thauminite Compass lines of the 1.8.9 version 2.1.189.32).
Run from the module root: python -I tools/original/extract.py"""
import re
SRC = '../../reference/src/ThaumicBases-1.3.1710.4/assets/thaumicbases/lang/en_US.lang'
SRC18 = '../../reference/src/ThaumicBases-2.1.189.32/assets/thaumicbases/lang/en_US.lang'
KEEP = re.compile(r'^(tc\.research_category\.THAUMICBASES|tile\.tobacco\.name|item\.resourcetobacco_leaves\.name|item\.greatwoodPipe\.name|'
                  r'item\.silverwoodPipe\.name|item\.tobacco\.|item\.tobaccoSeeds\.name|item\.mortar\.name|item\.tb\.bracelet\.|'
                  r'tc\.research_(name|text)\.TB\.Bracelet\.|tb\.rec\.bracelet\.|'
                  r'tc\.research_(name|text)\.TB\.(Tobacco|SilverwoodPipe)|tb\.rec\.(tobacco|etobacco|wtobacco|atobacco|mtobacco|witobacco|'
                  r'ttobacco|stobacco|satobacco|silverPipe)\.|'
                  # B3: thauminite
                  r'tile\.thauminiteBlock\.name|item\.resourcenuggetthauminite\.name|item\.resourcethauminite\.|item\.thauminite[A-Z]|'
                  r'item\.Wand\.thauminite\.cap|tc\.research_(name|text)\.(TB\.Thauminite|CAP_thauminite)|tb\.rec\.(thauminite|capthauminite)\.)')
KEEP18 = re.compile(r'^(item\.tb\.spawnerCompass\.name|tc\.research_(name|text)\.TB\.SpawnerCompass|tb\.rec\.sc\.page\.0|'
                    # B4: ukuleles, crystal clusters, brass bracelet
                    r'item\.tb\.ukulele\.\d\.name|tb\.ukulele\.type\.|item\.tb\.shardCluster\.|item\.tb\.bracelet\.brass|'
                    r'tc\.research_(name|text)\.TB\.(Clusters|Bracelet\.Brass|Ukulele)|tb\.rec\.(clusters|bracelet\.brass|ukulele)\.)')


def lines(src, rx):
    out = []
    for line in open(src, encoding='utf-8'):
        line = line.rstrip('\r\n')
        if '=' in line and rx.match(line):
            out.append(line)
    return out


out = lines(SRC, KEEP)
open('tools/original/en_US.lang', 'w', encoding='utf-8', newline='\n').write('\n'.join(out) + '\n')
print(len(out), 'lines')
out18 = lines(SRC18, KEEP18)
open('tools/original/en_US_tb18.lang', 'w', encoding='utf-8', newline='\n').write('\n'.join(out18) + '\n')
print(len(out18), 'lines (1.8.9)')
