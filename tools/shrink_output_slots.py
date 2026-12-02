#!/usr/bin/env python3
"""Redraws the big (26px) output slots of the machine GUIs as normal 18px slots, framed like the input slots
(black and white border, the same on all four sides; the 1.21 output frame had a thicker dark bottom).

Run from the repository root: python3 tools/shrink_output_slots.py
Prints the new item positions for the menus. Works on src/main/resources textures in place (run once).
"""
from PIL import Image

A, B, C, D, E = (198, 198, 198, 255), (0, 0, 0, 255), (255, 255, 255, 255), (55, 55, 55, 255), (139, 139, 139, 255)
GUI = 'src/main/resources/assets/excessive_utilities/textures/gui/'
GAP = 6  # between slots, like the two input slots of the Enchanter

# texture: item positions of its big output slots (from the 1.21 menus)
TARGETS = {
    'crusher.png': [(101, 41), (133, 41)],
    'enchanter.png': [(127, 41)],
    'simple_machine.png': [(116, 41)],
    'resonator.png': [(105, 37)],
}


def slot(px, x0, y0):
    for y in range(18):
        for x in range(18):
            if y == 0:
                c = E if x == 17 else D
            elif y == 17:
                c = E if x == 0 else C
            elif x == 0:
                c = D
            elif x == 17:
                c = C
            else:
                c = E
            px[x0 + x, y0 + y] = c


def main():
    for name, items in TARGETS.items():
        im = Image.open(GUI + name).convert('RGBA')
        px = im.load()
        # old frame: big slot = item - 5 .. item + 20; frame 3px around it, 4px under it (dark band)
        left, top = items[0][0] - 5 - 3, items[0][1] - 5 - 3
        right, bottom = items[-1][0] - 5 + 25 + 3, items[0][1] - 5 + 25 + 4
        assert px[left, top] == B and px[right, bottom] == B, (name, px[left, top], px[right, bottom])
        cx, cy = (left + right + 1) / 2, (top + bottom + 1) / 2
        for y in range(top, bottom + 1):
            for x in range(left, right + 1):
                px[x, y] = A

        n = len(items)
        width = 18 * n + GAP * (n - 1)
        sx = round(cx - width / 2)
        sy = round(cy - 1 - 18 / 2)
        fl, ft, fr, fb = sx - 3, sy - 3, sx + width - 1 + 3, sy + 17 + 3
        for x in range(fl, fr + 1):
            px[x, ft] = B
            px[x, fb] = B
        for y in range(ft, fb + 1):
            px[fl, y] = B
            px[fr, y] = B
        for x in range(fl + 1, fr):
            px[x, ft + 1] = C
            px[x, fb - 1] = C
        for y in range(ft + 1, fb):
            px[fl + 1, y] = C
            px[fr - 1, y] = C
        new_items = []
        for i in range(n):
            x0 = sx + i * (18 + GAP)
            slot(px, x0, sy)
            new_items.append((x0 + 1, sy + 1))
        im.save(GUI + name)
        print(name, 'items at', new_items)


if __name__ == '__main__':
    main()
