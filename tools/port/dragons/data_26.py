#!/usr/bin/env python3
"""Brings the Dragons and Live Engine data packs (written for 1.20.1, with some 1.20.5 fields beside) to 26.2.

- folders: 1.21 made them singular (recipes -> recipe, loot_tables -> loot_table, tags/items -> tags/item, ...)
- recipes: ingredients are plain ids or "#tags"; results are {id, count, components} and dyed_color is an int now,
  its show_in_tooltip moved to tooltip_display; custom_model_data is a record ({floats: [n]})
- advancements: icons are {id, count?, components?}; the 1.20.1 twin fields (icon.item, location.structure) are
  dropped where the 1.21 one is beside them; an entity predicate's type is its minecraft:entity_type sub-predicate
- loot tables: looting_enchant became enchanted_count_increase (enchantment minecraft:looting)

Usage: tools/port/dragons/data_26.py <resources dir>...   (renames with git mv; rewrites JSON in place)
"""
import json
import os
import subprocess
import sys

FOLDERS = {
    'advancements': 'advancement', 'recipes': 'recipe', 'loot_tables': 'loot_table', 'structures': 'structure',
    'predicates': 'predicate', 'item_modifiers': 'item_modifier', 'functions': 'function',
}
TAG_FOLDERS = {
    'blocks': 'block', 'items': 'item', 'entity_types': 'entity_type', 'fluids': 'fluid', 'game_events': 'game_event',
    'functions': 'function',
}


def git_mv(src, dst):
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    if not os.path.exists(dst):
        subprocess.run(['git', 'mv', src, dst], check=True)
        return
    # merge into a folder that is already there
    for name in os.listdir(src):
        s, d = os.path.join(src, name), os.path.join(dst, name)
        if os.path.isdir(s):
            git_mv(s, d)
        elif os.path.exists(d):
            sys.exit(f'both {s} and {d} exist')
        else:
            subprocess.run(['git', 'mv', s, d], check=True)
    if not os.listdir(src):
        os.rmdir(src)


def rename_folders(data):
    for ns in sorted(os.listdir(data)):
        root = os.path.join(data, ns)
        for old, new in FOLDERS.items():
            if os.path.isdir(os.path.join(root, old)):
                git_mv(os.path.join(root, old), os.path.join(root, new))
        tags = os.path.join(root, 'tags')
        if os.path.isdir(tags):
            for old, new in TAG_FOLDERS.items():
                if os.path.isdir(os.path.join(tags, old)):
                    git_mv(os.path.join(tags, old), os.path.join(tags, new))


def ingredient(v):
    if isinstance(v, str):
        return v
    if isinstance(v, list):
        out = [ingredient(x) for x in v]
        return out[0] if len(out) == 1 else out
    if 'item' in v:
        return v['item']
    if 'tag' in v:
        return '#' + v['tag']
    sys.exit(f'unknown ingredient {v}')


def components(c):
    c = dict(c)
    dyed = c.get('minecraft:dyed_color')
    if isinstance(dyed, dict):
        c['minecraft:dyed_color'] = dyed['rgb']
        if dyed.get('show_in_tooltip') is False:
            hidden = c.setdefault('minecraft:tooltip_display', {}).setdefault('hidden_components', [])
            hidden.append('minecraft:dyed_color')
    cmd = c.get('minecraft:custom_model_data')
    if isinstance(cmd, (int, float)):
        # 1.20's CustomModelData int is the first float of 26.2's record (range_dispatch custom_model_data, index 0)
        c['minecraft:custom_model_data'] = {'floats': [float(cmd)]}
    return c


def stack(s):
    if isinstance(s, str):
        return {'id': s}
    out = {'id': s.get('id', s.get('item'))}
    if s.get('count', 1) != 1:
        out['count'] = s['count']
    if s.get('components'):
        out['components'] = components(s['components'])
    elif s.get('nbt'):
        sys.exit(f'stack with 1.20.1 nbt only: {s}')
    return out


def recipe(d):
    if 'key' in d:
        d['key'] = {k: ingredient(v) for k, v in d['key'].items()}
    if 'ingredients' in d:
        d['ingredients'] = [ingredient(v) for v in d['ingredients']]
    if 'ingredient' in d:
        d['ingredient'] = ingredient(d['ingredient'])
    if 'result' in d:
        d['result'] = stack(d['result'])
    return d


def walk(o, fn):
    if isinstance(o, dict):
        o = fn(o)
        return {k: walk(v, fn) for k, v in o.items()}
    if isinstance(o, list):
        return [walk(v, fn) for v in o]
    return o


def advancement(d):
    display = d.get('display')
    if display and 'icon' in display:
        display['icon'] = stack(display['icon'])

    def fix(o):
        if 'structures' in o and 'structure' in o:
            o = {k: v for k, v in o.items() if k != 'structure'}
        return o
    d = walk(d, fix)
    # an entity predicate is a map of sub-predicates now: its entity type is minecraft:entity_type
    for criterion in d.get('criteria', {}).values():
        for key, value in criterion.get('conditions', {}).items():
            if key in ENTITY_FIELDS and isinstance(value, dict) and isinstance(value.get('type'), str):
                value['minecraft:entity_type'] = value.pop('type')
    return d


ENTITY_FIELDS = {'player', 'villager', 'entity', 'source', 'child', 'parent', 'partner', 'zombie', 'projectile',
                 'shooter', 'bystander', 'lightning', 'killing_blow'}


def loot(d):
    def fix(o):
        if o.get('function') == 'minecraft:looting_enchant':
            o = {k: v for k, v in o.items() if k != 'function'}
            o = {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', **o}
        if o.get('function') in ('minecraft:set_nbt',):
            sys.exit(f'unported loot function {o}')
        return o
    return walk(d, fix)


KINDS = {'recipe': recipe, 'advancement': advancement, 'loot_table': loot}


def convert(data):
    for ns in sorted(os.listdir(data)):
        for kind, fn in KINDS.items():
            top = os.path.join(data, ns, kind)
            for dirpath, _, files in os.walk(top):
                for f in files:
                    if not f.endswith('.json'):
                        continue
                    p = os.path.join(dirpath, f)
                    with open(p) as fh:
                        d = json.load(fh)
                    out = fn(d)
                    with open(p, 'w') as fh:
                        json.dump(out, fh, indent=2)
                        fh.write('\n')


for res in sys.argv[1:]:
    data = os.path.join(res, 'data')
    rename_folders(data)
    convert(data)
