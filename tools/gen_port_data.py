#!/usr/bin/env python3
"""Regenerates the converted data under src/port/resources from the 1.21.1 generated data.

Run from the repository root after porting more blocks/items:  python3 tools/gen_port_data.py

The Kotlin sources in src/port/kotlin/.../registry are the source of truth: block and item names are
read from them, then
  * block loot tables are copied (loot_table/ -> loot_tables/) for blocks that exist,
  * vanilla tags (mineable/*, planks, stone_bricks) are rewritten with only the entries that exist,
    in the 1.20.1 folder names (tags/blocks, tags/items).
Only the registration patterns used in the port are understood; see parse_names().
"""
import json
import os
import re
import shutil

REG = 'src/port/kotlin/dev/aaronhowser/mods/excessive_utilities/registry/'
GEN = 'src/generated/resources/data/'
OUT = 'src/port/resources/data/'
COLORS = "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
MOD = 'excessive_utilities'


def parse_names():
    blocks_src = open(REG + 'ModBlocks.kt').read()
    items_src = open(REG + 'ModItems.kt').read()

    blocks, block_without_item = set(), set()
    for m in re.finditer(r'(registerBlock|registerCopied)\("([a-z_0-9]+)"([^\n]*)', blocks_src):
        name, rest = m.group(2), m.group(3)
        blocks.add(name)
        if 'withItem = false' in rest:
            block_without_item.add(name)
    # plain glass blocks are registered from a list of names
    for name in ('PLAIN_GLASSES', 'PLACEHOLDER_MACHINES'):
        m = re.search(name + r'[^=]*=\s*listOf\((.*?)\)\.map', blocks_src, re.S)
        if m:
            blocks |= set(re.findall(r'"([a-z_0-9]+)"', m.group(1)))
    for fam in re.findall(r'colorFamily\("([a-z_0-9]+)"', blocks_src):
        blocks |= {f'{fam}_{c}' for c in COLORS}
    for base in re.findall(r'compressedBlocks\("([a-z_0-9]+)"', blocks_src):
        blocks |= {f'compressed_{base}_{i}' for i in range(1, 17)}

    items = set(re.findall(r'(?:basic\(|sickle\(|ITEM_REGISTRY\.register\()"([a-z_0-9]+)"', items_src))
    items |= blocks - block_without_item
    return blocks, items


def convert_loot_functions(node):
    """1.21 copy_components of the drum tank -> 1.20.1 copy_nbt into BlockEntityTag (the drum reloads it when placed)."""
    if isinstance(node, dict):
        # Other copy_components: copy the block entity's NBT keys into BlockEntityTag (placing it loads them back).
        if node.get('function') == 'minecraft:copy_components' and node.get('include') in (
                ['minecraft:block_entity_data'], [f'{MOD}:magical_snow_globe_progress']):
            keys = ['Progress'] if node['include'] == [f'{MOD}:magical_snow_globe_progress'] else [
                'SpawnData', 'SpawnPotentials', 'Delay', 'MinSpawnDelay', 'MaxSpawnDelay', 'SpawnCount',
                'MaxNearbyEntities', 'RequiredPlayerRange', 'SpawnRange']
            node.clear()
            node.update({'function': 'minecraft:copy_nbt', 'source': 'block_entity',
                         'ops': [{'source': k, 'target': f'BlockEntityTag.{k}', 'op': 'replace'} for k in keys]})
            return
        if node.get('function') == 'minecraft:copy_components' and node.get('include') == [f'{MOD}:tank']:
            node.clear()
            node.update({'function': 'minecraft:copy_nbt', 'source': 'block_entity',
                         'ops': [{'source': 'Tank', 'target': 'BlockEntityTag.Tank', 'op': 'replace'}]})
            return
        # 1.21 item sub-predicate {"predicates": {"minecraft:enchantments": [...]}} -> 1.20.1 {"enchantments": [...]}
        preds = node.get('predicates')
        if isinstance(preds, dict) and set(preds) == {'minecraft:enchantments'}:
            del node['predicates']
            node['enchantments'] = [{'enchantment': e['enchantments'], 'levels': e.get('levels', {})}
                                    for e in preds['minecraft:enchantments']]
        # 1.21 block predicate {"blocks": "#c:x"} -> 1.20.1 {"tag": "forge:x"} (a bad predicate voids the whole table).
        blocks = node.get('blocks')
        if isinstance(blocks, str):
            del node['blocks']
            if blocks.startswith('#'):
                tag = blocks[1:]
                if tag.startswith('c:'):
                    tag = 'forge:' + tag[2:]
                node['tag'] = tag
            else:
                node['blocks'] = [blocks]
        for v in node.values():
            convert_loot_functions(v)
    elif isinstance(node, list):
        for v in node:
            convert_loot_functions(v)


def write_tag(path, values):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump({'replace': False, 'values': values}, f, indent=2)
        f.write('\n')


def main():
    blocks, items = parse_names()
    print(f'{len(blocks)} blocks, {len(items)} items registered in the port')

    # Loot tables
    src = GEN + f'{MOD}/loot_table/blocks/'
    dst = OUT + f'{MOD}/loot_tables/blocks/'
    shutil.rmtree(dst, ignore_errors=True)
    os.makedirs(dst)
    missing = []
    for name in sorted(blocks):
        f = src + name + '.json'
        if os.path.exists(f):
            table = json.load(open(f))
            convert_loot_functions(table)
            with open(dst + name + '.json', 'w') as out:
                json.dump(table, out, indent=2)
        else:
            missing.append(name)
    print(f'loot tables: {len(blocks) - len(missing)} copied, {len(missing)} without one: {missing}')

    # Tags
    jobs = [
        ('block', 'blocks', blocks, ['mineable/pickaxe', 'mineable/axe', 'mineable/shovel', 'planks', 'stone_bricks', 'dirt',
                                    'infiniburn_overworld', 'soul_fire_base_blocks']),
        ('item', 'items', items, ['planks', 'stone_bricks']),
    ]
    for src_dir, dst_dir, known, tags in jobs:
        for tag in tags:
            data = json.load(open(f'{GEN}minecraft/tags/{src_dir}/{tag}.json'))
            values = [v for v in data['values']
                      if isinstance(v, str) and v.startswith(MOD + ':') and v.split(':')[1] in known]
            write_tag(f'{OUT}minecraft/tags/{dst_dir}/{tag}.json', values)
            print(f'tag {dst_dir}/{tag}: {len(values)}')


if __name__ == '__main__':
    main()
