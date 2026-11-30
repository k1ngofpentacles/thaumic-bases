"""One-off: copies the lines of Thaumic Bases' en_US.lang (CC BY-SA 4.0, Modbder) this module uses into tools/original/en_US.lang (1.3.1710.4)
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
                  r'item\.Wand\.thauminite\.cap|tc\.research_(name|text)\.(TB\.Thauminite|CAP_thauminite)|tb\.rec\.(thauminite|capthauminite)\.|'
                  # B5a: alchemy entries, decor blocks, crystal blocks and slabs
                  r'tile\.(quicksilverB|crystalBlock|salisMundusBlock|eldritchArk|ironGreatwood|TBold|tb\.slab\.|tb\.crystalslab\.)|'
                  r'tc\.research_(name|text)\.TB\.(AdvancedEntropy|MasterEntropy|StrongEntropy|SimpleDublication|OreDestruction|Amber|DecoBlocks|'
                  r'Quicksilver|SM|SMB|AlchemyRestoration|Backprocessing|CrystalBlocks)=|'
                  r'tb\.rec\.(advEntr|mastEntr|strEntr|simDup|oreDestr|amber|decoBlocks|cinnabar|sm|smb|alcRest|backProc|cBlocks)\.|'
                  # B5b: plants, fragments, syrup, pyrofluid
                  r'tile\.(plax|aurelia|aureliaPetal|metalleat|lucrite|knose|sweed|lazullia|rainbowCactus|redlonStem|ashroom|flaxium|glieonia|'
                  r'briar|voidPlant|pyrofluid)\.name|'
                  r'item\.(plaxSeeds|metalleatSeeds|lucriteSeeds|knoseSeed|knoseFragment\.|sweedSeeds|lazulliaSeeds|redlonSeeds|glieoniaSeed|'
                  r'rosehipSyrup|voidSeed|resourcebriar_seedbag|resourceaurelia_petal|pyrofluidBucket)|tb\.txt\.knoseFragment|'
                  r'tc\.research_(name|text)\.TB\.(BasicPlants|Plax|Briar|Aurelia|Knose|Ashroom|Glieonia|Flaxium|Metalleat|Lazullia|RainbowCacti|Lucrite|'
                  r'Redlon|VoidSeed|Pyrofluid)=|tb\.rec\.(basicPlants|plax|briar|aurelia|knose|ashroom|glieonia|flaxium|metalleat|lazullia|rainCacti|'
                  r'lucrite|redlon|voidSeed|pyrofluid)\.|'
                  # B6: the four trees
                  r'tile\.(goldenOak(Sapling|Leaves)|peacefullTree(Sapling|Log|Leaves)|netherTree(Sapling|Log|Leaves)|enderTree(Sapling|Log|Leaves)|'
                  r'enderPlanks)\.name|tc\.research_(name|text)\.TB\.(GoldenOak|EnderSapling|NetherSapling|PeacefulSapling)=|'
                  r'tb\.rec\.(goldenOak|enderTree|netherTree|peacefulTree)\.|'
                  # B7: campfire, brazier, spikes, bloody robes, void tools, the Crying Obelisk
                  r'tile\.(spike(iron|thaumic|void)|cryingObsidian|tb\.campfire|tb\.brazier)\.name|'
                  r'item\.(resourcebloodycloth|bloodyChest|bloodyLegs|bloodyBoots|tb\.voidShears|tb\.voidFAS)\.name|tb\.txt\.spawnSet=|'
                  r'tc\.research_(name|text)\.TB\.(Spike\.Iron|Spike\.Thaumic|Spike\.Void|BloodyRobes|CryingObs|Campfire|Brazier)=|'
                  r'tb\.rec\.(spikeIron|spikeThaumic|spikeVoid|bloodyRobes|cryingObs|campfire|brazier)\.|'
                  # B7 part B: the anvils, the thaumium and void wand rods, Herobrine's Scythe
                  r'tile\.(thaumicAnvil|voidAnvil)\.|item\.Wand\.tb(thaumium|void)\.rod=|item\.(resourcethaumium_wand_core|resourcevoid_wand_core|herobrinesScythe)\.name|'
                  r'tc\.research_(name|text)\.(TB\.(ThaumicAnvil|VoidAnvil|HerobrinesScythe)|ROD_(tbthaumium|tbvoid))=|'
                  r'tb\.rec\.(thaumicAnvil|voidAnvil|hScythe|thaumRod|voidRod)\.|'
                  # B8 part A: the five enchantments
                  r'enchantment\.(elderKnowledge|eldritchBane|magicTouch|tainted|vaporising)=|'
                  r'tc\.research_(name|text)\.TB\.(Enchantments|ElderKnowledge|EldritchBane|MagicTouch|Vaporising|Tainted)=|'
                  r'tb\.rec\.enchantments\.|'
                  # B8 part B: the four wand foci and their upgrades
                  r'tc\.research_(name|text)\.TB\.Foci\.(Drain|Experience|Flux|Activation)=|tb\.rec\.(drainFoci|expFoci|fluxFoci|actFoci)\.|'
                  r'tb\.foci\.(aquatic|netheric|decomposing|vaporizing|warping|crystalization|calming)\.|'
                  # B10: the Thaumic Relocator
                  r'tile\.thaumicRelocator\.name|tc\.research_(name|text)\.TB\.Relocator=|tb\.rec\.relocator\.|'
                  # B11 part B: the linking devices (1.3 text; the 1.8.9 file is below)
                  r'tile\.nodeLinker\.name|tc\.research_(name|text)\.TB\.NodeLinker=|tb\.rec\.nodeLink\.|tb\.txt\.link|'
                  # B12b: the Advanced Alchemical Furnace page (part 1); Concentrated Taint's name and three messages (part 3)
                  r'tc\.research_(name|text)\.TB\.AdvAlc=|tb\.rec\.advAlc\.|item\.concentratedTaint\.name|tb\.txt\.(howlBelow|howlDeeper|taintDevelop)=)')
KEEP18 = re.compile(r'^(item\.tb\.spawnerCompass\.name|tc\.research_(name|text)\.TB\.SpawnerCompass|tb\.rec\.sc\.page\.0|'
                    # B4: ukuleles, crystal clusters, brass bracelet
                    r'item\.tb\.ukulele\.\d\.name|tb\.ukulele\.type\.|item\.tb\.shardCluster\.|item\.tb\.bracelet\.brass|'
                    r'tc\.research_(name|text)\.TB\.(Clusters|Bracelet\.Brass|Ukulele)|tb\.rec\.(clusters|bracelet\.brass|ukulele)\.|'
                    # B6: the 1.8.9 wood (golden oak log, the four planks and slabs)
                    r'tile\.nodeLinker\.name|tc\.research_(name|text)\.TB\.NodeLinker=|tb\.rec\.nodeLink\.|tb\.txt\.link|'
                    r'tile\.(goldenTreeLog|enderTreePlanks|goldenOakPlanks|peacefullTreePlanks|netherTreePlanks)\.name|tile\.tb\.woodSlab\.)')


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
