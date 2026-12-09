#!/usr/bin/env python3
"""Resources (no Java) of Redstone Control 2 (1.16.5) + bundled CD4017BE_lib -> Forge 1.12.2 mod `rs_ctr2`.
Re-runnable: overwrites files under src/main/resources (does not delete stale ones).
Run: python3 -I tools/convert_assets.py"""
import glob, itertools, json, os, re, shutil

P = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = '/home/user/mc-mods/research/src-rc2'
RC = f'{SRC}/RedstoneControl2/src/main/resources'
LIB = f'{SRC}/CD4017BE_lib/src/resources'
OUT = f'{P}/src/main/resources'
A = f'{OUT}/assets/rs_ctr2'
NS = 'rs_ctr2'
LOG = []

def log(msg):
    if msg not in LOG:
        LOG.append(msg)

# ---------- item ids ----------
# 1.16 id -> (1.12 id, meta or None). Items with subtypes in 1.12 MUST carry "data" in recipes.
SUBST = {
    'minecraft:smooth_stone_slab': ('minecraft:stone_slab', 0),
    'minecraft:stonecutter': ('minecraft:shears', None),
    'minecraft:netherite_ingot': ('minecraft:diamond', None),
    'minecraft:zombie_head': ('minecraft:skull', 2),
    'minecraft:ink_sac': ('minecraft:dye', 0),
    'minecraft:lapis_lazuli': ('minecraft:dye', 4),
    'minecraft:coal': ('minecraft:coal', 0),  # same item, 1.12 needs meta (charcoal = 1)
}
OK112 = set('''book bucket chest clock comparator crafting_table diamond dispenser dropper ender_eye ender_pearl
glass_pane glowstone glowstone_dust gold_nugget gold_ingot hopper iron_axe iron_bars iron_ingot iron_nugget iron_pickaxe
iron_shovel iron_trapdoor light_blue_glazed_terracotta obsidian paper piston quartz redstone redstone_torch repeater
lever stone_button wooden_hoe wooden_pickaxe sign shears stone_slab skull dye coal'''.split())

def map_item(i):
    if ':' not in i:
        log(f'un-namespaced id "{i}" -> minecraft:{i}')
        i = 'minecraft:' + i
    if i in SUBST:
        n, m = SUBST[i]
        if n != i:
            log(f'SUBST {i} -> {n}' + (f' data {m}' if m is not None else ''))
        return n, m
    if i.startswith('minecraft:') and i[10:] not in OK112:
        raise SystemExit(f'unknown/unchecked vanilla id {i}: add to SUBST or OK112')
    return i, None

def fix_items(o):
    """map every {"item": "<id>", ...} object in place (recipes, predicates, icons)"""
    if isinstance(o, dict):
        if isinstance(o.get('item'), str):
            o['item'], m = map_item(o['item'])
            if m is not None:
                o['data'] = m
        for v in o.values():
            fix_items(v)
    elif isinstance(o, list):
        for v in o:
            fix_items(v)
    return o

# ---------- io ----------
def rd(path):
    t = open(path, encoding='utf-8').read().replace('cd4017be_lib:', NS + ':')
    return json.loads(t, strict=False)  # some upstream models have raw tabs inside strings

def wr(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent='\t', ensure_ascii=False)
        f.write('\n')

def wtext(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, 'w', encoding='utf-8').write(text)

def files(root, pat):
    return sorted(glob.glob(f'{root}/{pat}', recursive=True))

ASSET_ROOTS = [f'{RC}/assets/rs_ctr2', f'{LIB}/assets/cd4017be_lib']
DATA_ROOTS = [f'{RC}/data/rs_ctr2', f'{LIB}/data/cd4017be_lib']
count = {}
def cnt(k):
    count[k] = count.get(k, 0) + 1

seen = {}
def claim(dst, src):
    if dst in seen:
        raise SystemExit(f'path collision {dst}: {seen[dst]} vs {src}')
    seen[dst] = src

# ---------- textures / sounds / rcp ----------
for root in ASSET_ROOTS:
    for f in files(root, 'textures/**/*.png') + files(root, 'sounds/**/*.ogg') + files(root, 'models/**/*.rcp'):
        rel = os.path.relpath(f, root)
        claim(rel, f)
        os.makedirs(os.path.dirname(f'{A}/{rel}'), exist_ok=True)
        if f.endswith('.rcp'):
            wtext(f'{A}/{rel}', open(f, encoding='utf-8').read().replace('cd4017be_lib:', NS + ':'))
        else:
            shutil.copyfile(f, f'{A}/{rel}')
        cnt(rel.split('/')[0])
    for f in files(root, 'textures/**/*.mcmeta'):
        raise SystemExit(f'mcmeta found, check animation frames by hand: {f}')
    if os.path.exists(f'{root}/sounds.json'):
        claim('sounds.json', root)
        wr(f'{A}/sounds.json', rd(f'{root}/sounds.json'))  # 1.12 format identical ("category" ignored)

# ---------- models ----------
VTEX = {  # vanilla texture paths 1.16 -> 1.12
    'minecraft:block/smooth_stone': 'minecraft:blocks/stone_slab_top',
    'minecraft:block/white_concrete': 'minecraft:blocks/concrete_white',
}
def vtex(t):
    if t in VTEX:
        log(f'TEXTURE {t} -> {VTEX[t]}')
        return VTEX[t]
    if t.startswith('minecraft:block/'):
        return 'minecraft:blocks/' + t[16:]
    if t.startswith('minecraft:item/'):
        return 'minecraft:items/' + t[15:]
    return t

for root in ASSET_ROOTS:
    for f in files(root, 'models/**/*.json'):
        rel = os.path.relpath(f, root)
        claim(rel, f)
        d = rd(f)
        p = d.get('parent')
        if p and p.startswith('minecraft:'):
            d['parent'] = p[10:]
        d.pop('render_type', None)
        t = d.get('textures')
        if t:
            for k, v in t.items():
                t[k] = vtex(v)
            for k, v in t.items():  # flatten same-file alias chains
                seen_a = set()
                while v.startswith('#') and v[1:] in t and v not in seen_a:
                    seen_a.add(v)
                    v = t[v[1:]]
                t[k] = v
        wr(f'{A}/{rel}', d)
        cnt('models')

# ---------- blockstates ----------
for root in ASSET_ROOTS:
    for f in files(root, 'blockstates/*.json'):
        rel = os.path.relpath(f, root)
        claim(rel, f)
        d = rd(f)
        vs = {}
        for k, v in d['variants'].items():
            for m in (v if isinstance(v, list) else [v]):
                m['model'] = re.sub(r'^(\w+):block/', r'\1:', m['model'])
            vs[k or 'normal'] = v
        d['variants'] = vs
        wr(f'{A}/{rel}', d)
        cnt('blockstates')

# ---------- lang ----------
langs = {}
for root, is_lib in ((ASSET_ROOTS[0], False), (ASSET_ROOTS[1], True)):
    for f in files(root, 'lang/*.json'):
        loc = os.path.basename(f)[:-5].lower()
        out = langs.setdefault(loc, {})
        for k, v in json.load(open(f, encoding='utf-8')).items():
            if is_lib:
                k = k.replace('cd4017be_lib', NS)
            if k in out:
                if out[k] != v:
                    log(f'lang {loc}: lib key {k} collides with RC2 key, kept RC2 value')
                continue
            out[k] = v
for loc, d in langs.items():
    lines = []
    keys = set(d)
    for k, v in d.items():
        v = v.replace('\r', '').replace('\n', '\\n')
        lines.append(f'{k}={v}')
        m = re.fullmatch(r'(item|block)\.rs_ctr2\.([^.]+)', k)
        if m:
            a = (f'item.rs_ctr2.{m[2]}.name' if m[1] == 'item' else f'tile.rs_ctr2.{m[2]}.name')
            if a not in keys:
                lines.append(f'{a}={v}')
    # Forge PARSE_ESCAPES: turn literal \n into newlines; keep other backslashes (Patchouli macros) by doubling them
    lines = [re.sub(r'\\(?![nu\\])', r'\\\\', l) for l in lines]
    wtext(f'{A}/lang/{loc}.lang', '#PARSE_ESCAPES\n' + '\n'.join(lines) + '\n')
    cnt('lang')

# ---------- tags (only used to expand ingredients / predicates) ----------
TAGS = {f'{NS}:' + os.path.basename(f)[:-5]: rd(f)['values'] for f in files(DATA_ROOTS[0], 'tags/items/*.json')}
TAGS['minecraft:signs'] = ['minecraft:sign']

def tag_items(t):
    if t not in TAGS:
        raise SystemExit(f'unknown tag {t}')
    log(f'TAG {t} expanded to {TAGS[t]}')
    return TAGS[t]

# ---------- recipes ----------
for root in DATA_ROOTS:
    for f in files(root, 'recipes/*.json'):
        name = os.path.basename(f)
        claim('recipes/' + name, f)
        d = rd(f)
        if d['type'] not in ('minecraft:crafting_shaped', 'minecraft:crafting_shapeless'):
            wr(f'{A}/assembler_recipes/{name}', d)  # none exist upstream; kept out of 1.12 recipe loader
            log(f'non-crafting recipe {name} ({d["type"]}) -> assembler_recipes/')
            continue
        def ing(x):
            if isinstance(x, list):
                return [i for y in x for r in [ing(y)] for i in (r if isinstance(r, list) else [r])]
            if 'tag' in x:
                return [{'item': i} for i in tag_items(x['tag'])]
            return x
        if 'key' in d:
            d['key'] = {k: ing(v) for k, v in d['key'].items()}
        if 'ingredients' in d:
            d['ingredients'] = [ing(v) for v in d['ingredients']]
        fix_items(d)
        if d['result']['item'] == 'patchouli:guide_book':
            d['result'].setdefault('data', 0)
        wr(f'{A}/recipes/{name}', d)
        cnt('recipes')

# ---------- advancements ----------
TRIGGERS = {'minecraft:item_used_on_block': 'rs_ctr2:item_used_on_block'}

def variants(o):
    if isinstance(o, dict):
        if isinstance(o.get('tag'), str):
            rest = {k: v for k, v in o.items() if k != 'tag'}
            return [dict(rest, item=i) for i in tag_items(o['tag'])]
        out = [{}]
        for k, v in o.items():
            out = [dict(c, **{k: x}) for c in out for x in variants(v)]
        return out
    if isinstance(o, list):
        return [list(c) for c in itertools.product(*[variants(v) for v in o])]
    return [o]

for root in DATA_ROOTS:
    for f in files(root, 'advancements/**/*.json'):
        rel = os.path.relpath(f, root)
        claim(rel, f)
        d = rd(f)
        names, crit = {}, {}
        for n, c in d['criteria'].items():
            if c['trigger'] in TRIGGERS:
                log(f'TRIGGER {c["trigger"]} (not in 1.12) -> {TRIGGERS[c["trigger"]]} in {rel} (Java must register it)')
                c['trigger'] = TRIGGERS[c['trigger']]
            vs = variants(c)
            names[n] = [n] if len(vs) == 1 else [f'{n}_{i}' for i in range(len(vs))]
            for nn, v in zip(names[n], vs):
                crit[nn] = v
        if any(len(v) > 1 for v in names.values()):
            groups = d.get('requirements') or [[n] for n in d['criteria']]
            d['requirements'] = [[x for n in g for x in names[n]] for g in groups]
        d['criteria'] = crit
        fix_items(d)
        wr(f'{A}/{rel}', d)
        cnt('advancements')

# advancement reward loot table (not a block drop): 1.12 needs pool names, Java must LootTableList.register it
for f in files(DATA_ROOTS[0], 'loot_tables/*.json'):
    d = rd(f)
    d.pop('type', None)
    for i, p in enumerate(d['pools']):
        p.setdefault('name', f'pool{i}')
        for e in p['entries']:
            e['type'] = e['type'].replace('minecraft:', '')
    wr(f'{A}/loot_tables/{os.path.basename(f)}', d)
    cnt('loot_tables')

# ---------- circuit tests ----------
for f in files(DATA_ROOTS[0], 'circuit_test/*'):
    os.makedirs(f'{A}/circuit_test', exist_ok=True)
    shutil.copyfile(f, f'{A}/circuit_test/{os.path.basename(f)}')
    cnt('circuit_test')

# ---------- patchouli ----------
BOOK = f'{DATA_ROOTS[0]}/patchouli_books'
def book_item(s):
    if s.startswith('#') or s.startswith('ore:'):
        return s
    i, m = map_item(s)
    return i if m is None else f'{i}:{m}'

def fix_book(o):
    if isinstance(o, dict):
        for k, v in o.items():
            if isinstance(v, str) and (k in ('icon', 'item') or k.endswith('.item')):
                o[k] = book_item(v)
            elif k == 'type' and isinstance(v, str) and v.startswith('patchouli:'):
                o[k] = v[10:]
            else:
                fix_book(v)
    elif isinstance(o, list):
        for v in o:
            fix_book(v)
    return o

for f in files(BOOK, '**/*.json'):
    rel = os.path.relpath(f, BOOK)
    d = rd(f)
    if rel.endswith('/book.json'):
        if 'link_color ' in d:  # upstream typo, ignored by Patchouli
            d['link_color'] = d.pop('link_color ')
        assert os.path.exists(f'{A}/models/item/manual.json') and os.path.exists(f'{A}/textures/item/manual.png')
    wr(f'{A}/patchouli_books/{rel}', fix_book(d))
    cnt('patchouli')

# ---------- mod metadata ----------
wr(f'{OUT}/mcmod.info', [{
    'modid': NS,
    'name': 'Redstone Control 2 Legacy',
    'description': 'Unofficial Forge 1.12.2 / Cleanroom port of Redstone Control 2: compact microblock logic circuits '
                   'and automation machinery. Coexists with the original Redstone Control 1 (rs_ctr).',
    'version': '${version}',
    'mcversion': '1.12.2',
    'url': 'https://github.com/CD4017BE/RedstoneControl2',
    'authorList': ['CD4017BE (Redstone Control 2, CD4017BE_lib)', 'Pride port: crunkazcanbe'],
    'credits': 'Redstone Control 2 by CD4017BE (MIT). Microblock system from CD4017BE_lib by CD4017BE (LGPL-3.0). '
               'Port made with AI (Claude Opus 5.5), directed by Josie.',
    'logoFile': '', 'updateUrl': '', 'parent': '', 'screenshots': [], 'dependencies': [],
}])
wr(f'{OUT}/pack.mcmeta', {'pack': {'pack_format': 3, 'description': 'Redstone Control 2 Legacy resources'}})

# ---------- self-check: every crafting ref resolves ----------
for f in files(A, 'advancements/**/*.json'):
    for r in json.load(open(f)).get('rewards', {}).get('recipes', []):
        assert os.path.exists(f'{A}/recipes/{r.split(":")[1]}.json'), (f, r)
assert not glob.glob(f'{A}/**/*cd4017be_lib*', recursive=True)
assert 'cd4017be_lib:' not in ''.join(open(f, encoding='utf-8', errors='ignore').read() for f in files(A, '**/*.json'))

print('counts:', dict(sorted(count.items())))
print('\n'.join(LOG))
