#!/usr/bin/env python3
"""Fixes the worldgen JSONs copied from 1.21 for 1.20.1.

1.20.1 int/float providers keep their fields inside a "value" object
({"type": "minecraft:uniform", "value": {"min_inclusive": 0, "max_inclusive": 3}}); 1.20.5+ dropped that wrapper.
Height providers (anchors like {"absolute": 5}) never had it.
Run from the repository root: python3 tools/port_worldgen.py
"""
import json
import os

ROOT = 'src/port/resources/data/excessive_utilities/worldgen'
PROVIDER_TYPES = {'minecraft:uniform', 'minecraft:biased_to_bottom', 'minecraft:clamped', 'minecraft:clamped_normal',
                  'minecraft:trapezoid'}


def is_number_provider(node):
    if node.get('type') not in PROVIDER_TYPES or 'value' in node:
        return False
    fields = {k: v for k, v in node.items() if k != 'type'}
    # clamped: {source, min_inclusive, max_inclusive}; the bounds are numbers. Height providers use anchor objects.
    return bool(fields) and all(isinstance(v, (int, float)) for k, v in fields.items() if k != 'source')


def fix(node):
    if isinstance(node, list):
        return [fix(n) for n in node]
    if not isinstance(node, dict):
        return node
    node = {k: fix(v) for k, v in node.items()}
    if is_number_provider(node):
        return {'type': node['type'], 'value': {k: v for k, v in node.items() if k != 'type'}}
    return node


def main():
    changed = 0
    for root, _, files in os.walk(ROOT):
        for f in files:
            path = os.path.join(root, f)
            data = json.load(open(path))
            fixed = fix(data)
            if fixed != data:
                json.dump(fixed, open(path, 'w'), indent=2)
                changed += 1
    print(f'{changed} worldgen files fixed')


if __name__ == '__main__':
    main()
