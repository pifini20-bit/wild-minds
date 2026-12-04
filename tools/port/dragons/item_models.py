#!/usr/bin/env python3
"""Writes 26.2's item definitions (assets/<ns>/items/<id>.json) for the Dragons port from its 1.20.1 item models.

1.20.1 chose an item's model in Java and in the model itself; 26.2 reads it from an item definition:
- Forge's separate_transforms loader (one model in the GUI, on the ground and in frames, another elsewhere) becomes a
  select on the display context with those three cases;
- overrides (the model with the highest threshold at or below the item's property) become a range_dispatch: vanilla's
  custom_model_data stays vanilla's (its first float), and properties a mod registered in Java (ItemProperties.register,
  the engine's ClientEvents.ITEM_PROPERTIES) are read through the Live Engine's liveengine:item_property, which calls the
  same function registered for the item and name;
- items given an ItemColor in Java (the engine's ClientEvents.ITEM_COLORS) get liveengine:item_color tints, which call
  it with each tint index, so the layers keep 1.20.1's colours.

Usage: tools/port/dragons/item_models.py <assets/<ns> dir> <ns> <item id>...  (ids given as id or id:tinted)
"""
import json
import os
import sys

ASSETS, NS = sys.argv[1], sys.argv[2]
ITEMS = sys.argv[3:]
GUI_ON_ITS_OWN = ['gui', 'ground', 'fixed']


def load(ref):
    ns, path = ref.split(':', 1) if ':' in ref else ('minecraft', ref)
    if ns != NS:
        return None
    with open(os.path.join(ASSETS, 'models', path + '.json')) as f:
        return json.load(f)


def qualified(ref):
    return ref if ':' in ref else 'minecraft:' + ref


def layers(ref):
    m = load(ref)
    if m is None:
        return 0
    n = sum(1 for k in m.get('textures', {}) if k.startswith('layer'))
    if n == 0 and 'parent' in m and m['parent'].split(':')[-1] not in ('item/generated', 'item/handheld'):
        return layers(m['parent'])
    return n


def plain(ref, tinted):
    node = {'type': 'minecraft:model', 'model': qualified(ref)}
    if tinted:
        n = max(layers(ref), 1)
        node['tints'] = [{'type': 'liveengine:item_color', 'index': i} for i in range(n)]
    return node


def model(ref, tinted):
    """The item model 1.20.1 drew for the model `ref`, as a 26.2 item model."""
    m = load(ref)
    if m is None:
        return plain(ref, tinted)
    if m.get('loader') == 'forge:separate_transforms':
        persp = m.get('perspectives', {})
        cases = {}
        for ctx, sub in persp.items():
            cases.setdefault(sub['parent'], []).append(ctx)
        base = model(m['base']['parent'], tinted)
        node = {
            'type': 'minecraft:select', 'property': 'minecraft:display_context',
            'cases': [{'when': ctxs if len(ctxs) > 1 else ctxs[0], 'model': model(sub, tinted)} for sub, ctxs in cases.items()],
            'fallback': base,
        }
    else:
        node = plain(ref, tinted)
    overrides = m.get('overrides') or []
    if overrides:
        names = {k for o in overrides for k in o['predicate']}
        if len(names) != 1:
            sys.exit(f'{ref}: overrides on several properties {names}')
        name = names.pop()
        if name == 'custom_model_data':
            prop = {'property': 'minecraft:custom_model_data'}
        else:
            prop = {'property': 'liveengine:item_property', 'name': qualified(name)}
        entries = sorted(((o['predicate'][name], o['model']) for o in overrides), key=lambda e: e[0])
        node = {
            'type': 'minecraft:range_dispatch', **prop,
            'entries': [{'threshold': t, 'model': model(r, tinted)} for t, r in entries],
            'fallback': node,
        }
    return node


os.makedirs(os.path.join(ASSETS, 'items'), exist_ok=True)
for item in ITEMS:
    tinted = item.endswith(':tinted')
    item = item.split(':')[0]
    if not os.path.exists(os.path.join(ASSETS, 'models', 'item', item + '.json')):
        sys.exit(f'no 1.20.1 model for {item}')
    with open(os.path.join(ASSETS, 'items', item + '.json'), 'w') as f:
        json.dump({'model': model(f'{NS}:item/{item}', tinted)}, f, indent=2)
        f.write('\n')
