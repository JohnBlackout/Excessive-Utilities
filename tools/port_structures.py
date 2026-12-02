#!/usr/bin/env python3
"""Copies the mod's structure templates into the port (data/<ns>/structures/), replacing 1.21-only blocks.

Run from the repository root: python3 tools/port_structures.py
"""
import gzip
import os
import struct

SRC = 'src/main/resources/data/excessive_utilities/structure/'
DST = 'src/port/resources/data/excessive_utilities/structures/'
# 1.21 blocks -> closest 1.20.1 block
REPLACE = {
    'minecraft:chiseled_tuff': 'minecraft:chiseled_deepslate',
    'minecraft:polished_tuff': 'minecraft:polished_deepslate',
    'minecraft:tuff_bricks': 'minecraft:deepslate_bricks',
}
DATA_VERSION_1_20_1 = 3465


def read(data):
    pos = [0]

    def rd(n):
        b = data[pos[0]:pos[0] + n]
        pos[0] += n
        return b

    def rstr():
        n = struct.unpack('>H', rd(2))[0]
        return rd(n).decode('utf8')

    def payload(t):
        if t == 1: return struct.unpack('>b', rd(1))[0]
        if t == 2: return struct.unpack('>h', rd(2))[0]
        if t == 3: return struct.unpack('>i', rd(4))[0]
        if t == 4: return struct.unpack('>q', rd(8))[0]
        if t == 5: return struct.unpack('>f', rd(4))[0]
        if t == 6: return struct.unpack('>d', rd(8))[0]
        if t == 7:
            n = struct.unpack('>i', rd(4))[0]
            return rd(n)
        if t == 8: return rstr()
        if t == 9:
            et = rd(1)[0]
            n = struct.unpack('>i', rd(4))[0]
            return (et, [payload(et) for _ in range(n)])
        if t == 10:
            d = []
            while True:
                tt = rd(1)[0]
                if tt == 0:
                    return d
                name = rstr()
                d.append([tt, name, payload(tt)])
        if t == 11:
            n = struct.unpack('>i', rd(4))[0]
            return list(struct.unpack('>%di' % n, rd(4 * n)))
        if t == 12:
            n = struct.unpack('>i', rd(4))[0]
            return list(struct.unpack('>%dq' % n, rd(8 * n)))
        raise ValueError(t)

    t = rd(1)[0]
    name = rstr()
    return t, name, payload(t)


def write(t, name, value):
    out = bytearray()

    def wstr(s):
        b = s.encode('utf8')
        out.extend(struct.pack('>H', len(b)))
        out.extend(b)

    def payload(t, v):
        if t == 1: out.extend(struct.pack('>b', v))
        elif t == 2: out.extend(struct.pack('>h', v))
        elif t == 3: out.extend(struct.pack('>i', v))
        elif t == 4: out.extend(struct.pack('>q', v))
        elif t == 5: out.extend(struct.pack('>f', v))
        elif t == 6: out.extend(struct.pack('>d', v))
        elif t == 7:
            out.extend(struct.pack('>i', len(v)))
            out.extend(v)
        elif t == 8: wstr(v)
        elif t == 9:
            et, items = v
            out.append(et)
            out.extend(struct.pack('>i', len(items)))
            for i in items:
                payload(et, i)
        elif t == 10:
            for tt, n, vv in v:
                out.append(tt)
                wstr(n)
                payload(tt, vv)
            out.append(0)
        elif t == 11:
            out.extend(struct.pack('>i', len(v)))
            out.extend(struct.pack('>%di' % len(v), *v))
        elif t == 12:
            out.extend(struct.pack('>i', len(v)))
            out.extend(struct.pack('>%dq' % len(v), *v))

    out.append(t)
    wstr(name)
    payload(t, value)
    return bytes(out)


def main():
    os.makedirs(DST, exist_ok=True)
    for fn in sorted(os.listdir(SRC)):
        if not fn.endswith('.nbt'):
            continue
        t, name, root = read(gzip.open(SRC + fn).read())
        changed = []
        for entry in root:
            if entry[1] == 'palette':
                for state in entry[2][1]:
                    for field in state:
                        if field[1] == 'Name' and field[2] in REPLACE:
                            changed.append(field[2])
                            field[2] = REPLACE[field[2]]
            if entry[1] == 'DataVersion':
                entry[2] = DATA_VERSION_1_20_1
        with gzip.open(DST + fn, 'wb') as f:
            f.write(write(t, name, root))
        print(f'{fn}: replaced {sorted(set(changed))}')


if __name__ == '__main__':
    main()
