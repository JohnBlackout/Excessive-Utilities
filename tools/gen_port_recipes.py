#!/usr/bin/env python3
"""Converts the vanilla-type crafting recipes of the 1.21.1 data into 1.20.1 format.

Run from the repository root:  python3 tools/gen_port_recipes.py   (run gen_port_data.py first if registries changed)

Vanilla crafting/smelting recipes and the mod's ported recipe types (see convert) are converted. A recipe is skipped when any
excessive_utilities item it uses (or produces) is not registered in the port yet, when it needs data components,
or when a tag has no 1.20.1 equivalent. Recipes of the mod's own types (machines, paintbrush, unstable...) come with those systems.
"""
import collections
import json
import os
import re
import shutil
import sys

sys.path.insert(0, os.path.dirname(__file__))
from gen_port_data import parse_names  # noqa: E402

SRC = 'src/generated/resources/data/excessive_utilities/recipe/'
OUT = 'src/port/resources/data/excessive_utilities/recipes/'
MOD = 'excessive_utilities'

# c: (NeoForge common) tag -> Forge tag, or {"item": id} where Forge has no tag for it, or None = unsupported
TAGS = {
    'c:dusts/redstone': 'forge:dusts/redstone', 'c:stones': 'forge:stone', 'c:obsidians/normal': 'forge:obsidian',
    'c:ingots/iron': 'forge:ingots/iron', 'c:cobblestones/normal': 'forge:cobblestone/normal',
    'c:storage_blocks/redstone': 'forge:storage_blocks/redstone', 'c:ingots/gold': 'forge:ingots/gold',
    'c:ender_pearls': 'forge:ender_pearls', 'c:storage_blocks/coal': 'forge:storage_blocks/coal',
    'c:storage_blocks/lapis': 'forge:storage_blocks/lapis', 'c:storage_blocks/quartz': 'forge:storage_blocks/quartz',
    'c:gems/diamond': 'forge:gems/diamond', 'c:rods/wooden': 'forge:rods/wooden', 'c:glass_blocks': 'forge:glass',
    'c:chests/wooden': 'forge:chests/wooden', 'c:gems/lapis': 'forge:gems/lapis', 'c:strings': 'forge:string',
    'c:dusts/glowstone': 'forge:dusts/glowstone', 'c:nuggets/gold': 'forge:nuggets/gold',
    'c:glass_blocks/colorless': 'forge:glass_colorless', 'c:feathers': 'forge:feathers', 'c:sands': 'forge:sand',
    'c:storage_blocks/iron': 'forge:storage_blocks/iron', 'c:storage_blocks/gold': 'forge:storage_blocks/gold',
    'c:rods/blaze': 'forge:rods/blaze', 'c:gunpowders': 'forge:gunpowder', 'c:gravels': 'forge:gravel',
    'c:storage_blocks/diamond': 'forge:storage_blocks/diamond', 'c:gems/emerald': 'forge:gems/emerald',
    'c:slime_balls': 'forge:slimeballs', 'c:end_stones': 'forge:end_stones', 'c:leathers': 'forge:leather',
    'c:ingots/netherite': 'forge:ingots/netherite', 'c:bones': 'forge:bones', 'c:gems/quartz': 'forge:gems/quartz',
    'c:sandstone/blocks': 'forge:sandstone', 'c:chests/ender': 'forge:chests/ender',
    'c:storage_blocks/netherite': 'forge:storage_blocks/netherite', 'c:crops': 'forge:crops',
    'c:ores/gold': 'forge:ores/gold', 'c:ores/quartz': 'forge:ores/quartz', 'c:ores/coal': 'forge:ores/coal',
    'c:ores/iron': 'forge:ores/iron', 'c:ores/redstone': 'forge:ores/redstone', 'c:ores/diamond': 'forge:ores/diamond',
    'c:ores/emerald': 'forge:ores/emerald', 'c:ores/lapis': 'forge:ores/lapis', 'c:cobblestones': 'forge:cobblestone',
    'c:cobblestones/deepslate': 'forge:cobblestone/deepslate', 'c:nuggets/iron': 'forge:nuggets/iron',
    # no Forge tag: use the plain vanilla item
    'c:redstone_lamps': {'item': 'minecraft:redstone_lamp'}, 'c:brick_blocks': {'item': 'minecraft:bricks'},
    'c:soul_sands': {'item': 'minecraft:soul_sand'}, 'c:glowstones': {'item': 'minecraft:glowstone'},
    'c:pistons': {'item': 'minecraft:piston'}, 'c:fences/nether_brick': {'item': 'minecraft:nether_brick_fence'},
    'c:bricks': {'item': 'minecraft:brick'}, 'c:player_workstations/crafting_tables': {'item': 'minecraft:crafting_table'},
    'c:bookshelves': 'forge:bookshelves', 'c:storage_blocks/bone_meal': {'item': 'minecraft:bone_block'},
}
# Pink things for the Pink Generator (Forge 1.20.1 has no "dyed" tags)
PINK_ITEMS = [f'minecraft:pink_{t}' for t in (
    'wool carpet bed banner stained_glass stained_glass_pane terracotta glazed_terracotta concrete concrete_powder '
    'candle shulker_box').split()] + ['minecraft:pink_dye']
TAGS['c:dyed/pink'] = [{'item': i} for i in PINK_ITEMS]
TAGS['c:foods/cooked_meat'] = [{'item': f'minecraft:{m}'} for m in
                              'cooked_beef cooked_porkchop cooked_chicken cooked_mutton cooked_rabbit'.split()]
# fluid tags
FLUID_TAGS = {'c:lava': 'minecraft:lava', 'c:milk': 'forge:milk', 'c:water': 'minecraft:water'}
for color in 'white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split():
    TAGS[f'c:dyes/{color}'] = f'forge:dyes/{color}'
# used by the Speed Upgrade recipes; the tag file is written below
OWN_TAGS = {f'{MOD}:speed_upgrades', f'{MOD}:corpse_parts'}


# Fuels for items of other mods in the user's pack (1.21 relies on c: tags those mods fill; Forge 1.20.1 has no
# such tags). Each group is an item tag with optional entries, so a missing mod is simply skipped.
# name: (generator_type, fe_per_tick, duration, [item ids])
EXTRA_FUELS = {
    'explosive/modded_tnt': ('explosive', 160, 3200, [
        'supplementaries:bomb', 'supplementaries:bomb_blue', 'supplementaries:bomb_spiky', 'evilcraft:lightning_bomb',
        'scguns:grenade', 'scguns:nail_bomb', 'scguns:swarm_bomb']),
    'explosive/modded_strong_tnt': ('explosive', 160, 6400, ['mekanismadditions:obsidian_tnt']),
    'explosive/modded_gunpowder': ('explosive', 160, 400, [
        'ae2:tiny_tnt', 'scguns:gunpowder_dust', 'evilcraft:redstone_grenade', 'evilcraft:lightning_grenade']),
    'explosive/gunpowder_sacks': ('explosive', 160, 3600, ['quark:gunpowder_sack']),
    # a bucket holds four bottles of dragon's breath; the empty bucket is given back
    'halitosis/modded_dragon_breath_buckets': ('halitosis', 40, 48000, ['create_dragons_plus:dragon_breath_bucket']),
}

# Longer lists (Chipped ice and snow variants, Twilight Forest / Tinkers skulls and bones), same format.
_more = os.path.join(os.path.dirname(__file__), 'modded_fuel_items.json')
if os.path.exists(_more):
    for _name, (_gen, _fe, _dur, _ids) in json.load(open(_more)).items():
        EXTRA_FUELS[_name] = (_gen, _fe, _dur, _ids)


class Skip(Exception):
    pass


def convert_ingredient(ing, items):
    if isinstance(ing, list):
        return [convert_ingredient(i, items) for i in ing]
    if ing.get('type') == 'neoforge:components':
        # enchantment requirements -> Forge partial NBT ingredient
        comps = ing.get('components', {})
        potion = comps.get('minecraft:potion_contents', {}).get('potion')
        if potion and isinstance(ing.get('items'), str):
            # A potion item: the datagen also wrote the item's default components, which 1.20.1 has no NBT for.
            return {'type': 'forge:partial_nbt', 'item': ing['items'], 'nbt': '{Potion:"' + potion + '"}'}
        own = components_to_snbt(comps)
        if own is not None and isinstance(ing.get('items'), str):
            if ing['items'].startswith(MOD + ':') and ing['items'].split(':')[1] not in items:
                raise Skip(f"item {ing['items']} not ported")
            return {'type': 'forge:partial_nbt', 'item': ing['items'], 'nbt': own}
        ench = comps.get('minecraft:enchantments', {}).get('levels')
        if set(comps) != {'minecraft:enchantments'} or not ench or not isinstance(ing.get('items'), str):
            raise Skip('unsupported component ingredient')
        entries = ','.join(f'{{id:"{k}",lvl:{v}s}}' for k, v in ench.items())
        return {'type': 'forge:partial_nbt', 'item': ing['items'], 'nbt': '{Enchantments:[' + entries + ']}'}
    if 'item' in ing:
        item = ing['item']
        if item.startswith(MOD + ':') and item.split(':')[1] not in items:
            raise Skip(f'item {item} not ported')
        out = {'item': item}
    elif 'tag' in ing:
        tag = ing['tag']
        if tag.startswith('c:'):
            mapped = TAGS.get(tag)
            if mapped is None:
                raise Skip(f'tag {tag}')
            if isinstance(mapped, list):
                out = [dict(m) for m in mapped]
                return out
            out = {'tag': mapped} if isinstance(mapped, str) else dict(mapped)
        elif tag in OWN_TAGS:
            out = {'tag': tag}
        elif tag.startswith(MOD + ':'):
            raise Skip(f'tag {tag}')
        else:
            out = {'tag': tag}
    else:
        raise Skip('unknown ingredient')
    if len(ing) > 1 and set(ing) - {'item', 'tag'}:
        raise Skip('ingredient with extra data')
    return out


def components_to_snbt(comps):
    """The mod's own data components -> the port's NBT keys (SNBT), or None if any component has no NBT form."""
    parts = []
    for key, value in comps.items():
        if key == f'{MOD}:opinium_core_contents':
            parts.append('OpiniumTier:"' + value['name']['translate'].rsplit('.', 1)[1] + '"')
        elif key == f'{MOD}:entity_type':
            parts.append(f'EntityType:"{value}"')
        elif key == f'{MOD}:angel_ring_type':
            parts.append(f'RingType:"{value}"')
        elif key == f'{MOD}:countdown':
            parts.append(f'Countdown:{value}')
        elif key == f'{MOD}:is_broken':
            parts.append('Broken:1b')
        elif key == 'minecraft:max_stack_size':
            pass  # the item decides its own stack size
        else:
            return None
    return '{' + ','.join(parts) + '}'


def convert_result(res, items):
    nbt = None
    if 'components' in res:
        nbt = components_to_snbt(res['components'])
        if nbt is None:
            raise Skip('result with components')
        res = {k: v for k, v in res.items() if k != 'components'}
    if set(res) - {'id', 'count'}:
        raise Skip('result with components')
    rid = res['id']
    if rid.startswith(MOD + ':') and rid.split(':')[1] not in items:
        raise Skip(f'result {rid} not ported')
    out = {'item': rid}
    if res.get('count', 1) != 1:
        out['count'] = res['count']
    if rid == f'{MOD}:opinium_core' and not nbt:
        nbt = '{OpiniumTier:"pathetic"}'  # the 1.21 default component; the next tier's recipe asks for it
    if nbt and nbt != '{}':
        out['nbt'] = nbt
    return out


def convert(d, items):
    t = d['type']
    out = {'type': t}
    if 'category' in d:
        out['category'] = d['category']
    if t == 'minecraft:crafting_shaped':
        out['pattern'] = d['pattern']
        out['key'] = {k: convert_ingredient(v, items) for k, v in d['key'].items()}
        out['result'] = convert_result(d['result'], items)
    elif t == 'minecraft:crafting_shapeless':
        out['ingredients'] = [convert_ingredient(i, items) for i in d['ingredients']]
        out['result'] = convert_result(d['result'], items)
    elif t == 'minecraft:smelting':
        out['ingredient'] = convert_ingredient(d['ingredient'], items)
        out['result'] = d['result']['id'] if isinstance(d['result'], dict) else d['result']
        out['experience'] = d.get('experience', 0)
        out['cookingtime'] = d.get('cookingtime', 200)
        if out['result'].startswith(MOD + ':') and out['result'].split(':')[1] not in items:
            raise Skip('result not ported')
    elif t == f'{MOD}:keep_paintbrush':
        pat = d['pattern']
        out['pattern'] = {'key': {k: convert_ingredient(v, items) for k, v in pat['key'].items()}, 'pattern': pat['pattern']}
        out['result'] = convert_result(d['result'], items)
    elif t == f'{MOD}:crusher':
        out['ingredient'] = convert_ingredient(d['ingredient'], items)
        out['primary_output'] = convert_result(d['primary_output'], items)
        if 'secondary_output' in d:
            out['secondary_output'] = convert_result(d['secondary_output'], items)
        for k in ('secondary_chance', 'ticks', 'fe_per_tick'):
            if k in d:
                out[k] = d[k]
    elif t == f'{MOD}:enchanter':
        for side in ('left', 'right'):
            out[side] = {'ingredient': convert_ingredient(d[side]['ingredient'], items), 'count': d[side].get('count', 1)}
        out['output'] = convert_result(d['output'], items)
        out['fe_per_tick'] = d['fe_per_tick']
        out['ticks'] = d['ticks']
        if 'enchanting_power' in d:
            out['enchanting_power'] = d['enchanting_power']
    elif t in (f'{MOD}:world_interaction_item', f'{MOD}:world_interaction_fluid'):
        # Block ingredients: a block id, or a tag written "#namespace:path" in the port's format.
        def block_ingredient(text):
            if text.startswith('#'):
                text = text[1:]
            elif ':' in text and text.split(':')[0] == 'c':
                pass
            else:
                return text
            mapped = TAGS.get(text, text) if text.startswith('c:') else text
            if not isinstance(mapped, str):
                raise Skip('tag not supported')
            return '#' + mapped
        for key in ('on', 'behind'):
            if key in d:
                out[key] = block_ingredient(d[key])
        if 'adjacent' in d:
            out['adjacent'] = [block_ingredient(b) for b in d['adjacent']]
        if t.endswith('_item'):
            out['output'] = convert_result(d['output'], items)
        else:
            out['output'] = {'fluid': d['output']['id'], 'amount': d['output'].get('amount', 1000)}
    elif t in (f'{MOD}:shaped_unstable', f'{MOD}:shaped_division', f'{MOD}:damage_glass_cutter'):
        pat = d['pattern']
        out['pattern'] = pat['pattern']
        out['key'] = {k: convert_ingredient(v, items) for k, v in pat['key'].items()}
        out['result'] = convert_result(d['result'], items)
        for k in ('stability', 'inversion'):
            if k in d:
                out[k] = d[k]
    elif t == f'{MOD}:snow_globe':
        pat = d['pattern']
        out['pattern'] = pat['pattern']
        out['key'] = {k: convert_ingredient(v, items) for k, v in pat['key'].items()}
        out['result'] = convert_result(d['result'], items)
    elif t == f'{MOD}:qed':
        # The port's QED recipe uses the vanilla shaped fields at the top level.
        pat = d['pattern']
        out['pattern'] = pat['pattern']
        out['key'] = {k: convert_ingredient(v, items) for k, v in pat['key'].items()}
        out['result'] = convert_result(d['result'], items)
        out['crystal_ticks'] = d['crystal_ticks']
    elif t == f'{MOD}:resonator':
        out['ingredient'] = convert_ingredient(d['ingredient'], items)
        out['output'] = convert_result(d['output'], items)
        out['gp_cost'] = d['gp_cost']
    elif t == f'{MOD}:single_item_fuel':
        out.update(generator_type=d['generator_type'], ingredient=convert_ingredient(d['ingredient'], items),
                   fe_per_tick=d['fe_per_tick'], duration=d['duration'])
    elif t == f'{MOD}:magmatic_fuel':
        out.update(ingredient=convert_fluid(d['ingredient']), fe_per_tick=d['fe_per_tick'], duration=d['duration'])
    elif t == f'{MOD}:item_and_fluid_fuel':
        out.update(generator_type=d['generator_type'],
                   item_ingredient=convert_ingredient(d['item_ingredient'], items),
                   fluid_ingredient=convert_fluid(d['fluid_ingredient']),
                   fe_per_tick=d['fe_per_tick'], duration=d['duration'])
    else:
        raise Skip(f'type {t}')
    return out


def convert_fluid(ing):
    """1.21 SizedFluidIngredient (flat) -> the port's {"tag"|"fluid", "amount"}."""
    out = {'amount': ing.get('amount', 1000)}
    if 'tag' in ing:
        tag = FLUID_TAGS.get(ing['tag'], ing['tag'] if not ing['tag'].startswith('c:') else None)
        if tag is None:
            raise Skip(f'fluid tag {ing["tag"]}')
        out['tag'] = tag
    elif 'fluid' in ing:
        out['fluid'] = ing['fluid']
    else:
        raise Skip('unknown fluid ingredient')
    return out


def main():
    _, items = parse_names()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    done, skipped = 0, collections.Counter()
    for root, _, files in os.walk(SRC):
        for fn in files:
            if not fn.endswith('.json'):
                continue
            path = os.path.join(root, fn)
            rel = os.path.relpath(path, SRC)
            d = json.load(open(path))
            try:
                out = convert(d, items)
            except Skip as e:
                reason = str(e)
                skipped[re.sub(r'item .*', 'item not ported', re.sub(r'result .*', 'result not ported', reason))] += 1
                continue
            dest = os.path.join(OUT, rel)
            os.makedirs(os.path.dirname(dest), exist_ok=True)
            json.dump(out, open(dest, 'w'), indent=2)
            done += 1
    # items tag for the speed upgrades
    tag_dir = 'src/port/resources/data/excessive_utilities/tags/items/'
    os.makedirs(tag_dir, exist_ok=True)
    json.dump({'values': [f'{MOD}:speed_upgrade', f'{MOD}:speed_upgrade_magical', f'{MOD}:speed_upgrade_ultimate']},
              open(tag_dir + 'speed_upgrades.json', 'w'), indent=2)
    json.dump({'values': ['minecraft:bone', 'minecraft:rotten_flesh']},
              open(tag_dir + 'corpse_parts.json', 'w'), indent=2)
    for name, (gen, fe, dur, ids) in EXTRA_FUELS.items():
        tag_path = f'generator_fuel/{name}'
        os.makedirs(os.path.dirname(tag_dir + tag_path), exist_ok=True)
        json.dump({'values': [{'id': i, 'required': False} for i in ids]},
                  open(tag_dir + tag_path + '.json', 'w'), indent=2)
        dest = os.path.join(OUT, 'generator_fuel', name + '.json')
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        json.dump({'type': f'{MOD}:single_item_fuel', 'generator_type': gen,
                   'ingredient': {'tag': f'{MOD}:{tag_path}'}, 'fe_per_tick': fe, 'duration': dur},
                  open(dest, 'w'), indent=2)
        done += 1
    print(f'recipes: {done} converted')
    for reason, n in skipped.most_common():
        print(f'  skipped {n}: {reason}')


if __name__ == '__main__':
    main()
