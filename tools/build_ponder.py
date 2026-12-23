#!/usr/bin/env python3
import gzip
import importlib
import json
import struct
from pathlib import Path

from common import ASSETS, JAVA, read_lang, write_lang


def tag(t, value):
    if t == 1: return struct.pack(">b", value)
    if t == 3: return struct.pack(">i", value)
    if t == 8:
        b = value.encode("utf-8"); return struct.pack(">H", len(b)) + b
    if t == 9:
        et, items = value
        return struct.pack(">bi", et, len(items)) + b"".join(tag(et, i) for i in items)
    if t == 10:
        out = b""
        for name, (vt, v) in value.items():
            out += struct.pack(">b", vt) + tag(8, name) + tag(vt, v)
        return out + b"\x00"
    if t == 11:
        return struct.pack(">i", len(value)) + b"".join(struct.pack(">i", v) for v in value)
    raise ValueError(t)


def compound(d):
    return (10, d)


def string(s):
    return (8, s)


def integer(i):
    return (3, i)


def int_array(v):
    return (11, list(v))


def int_list(v):
    return (9, (3, list(v)))


def fluid(id, amount):
    """A one-block Create (or plastic/titanium) tank's NBT; Create reads TankContent, not Fluid."""
    content = compound({"Fluid": compound({"id": string(id if ":" in id else f"fundamentals:{id}"), "amount": integer(amount)})}) if amount else compound({})
    return compound({"Size": integer(1), "Height": integer(1), "Window": (1, 1), "TankContent": content})


def structure(size, blocks):
    palette, index = [], {}
    entries = []
    for x, y, z, name, props, nbt in blocks:
        key = (name, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            entry = {"Name": string(name)}
            if props:
                entry["Properties"] = compound({k: string(v) for k, v in props.items()})
            palette.append(compound(entry))
        block = {"pos": int_list((x, y, z)), "state": integer(index[key])}
        if nbt is not None:
            block["nbt"] = nbt
        entries.append(compound(block))
    root = compound({"size": int_list(size), "entities": (9, (10, [])), "blocks": (9, (10, [e[1] for e in entries])),
                     "palette": (9, (10, [p[1] for p in palette])), "DataVersion": integer(3955)})
    return gzip.compress(b"\x0a" + tag(8, "") + tag(10, root[1]), mtime=0)


def scenes():
    for path in sorted((Path(__file__).parent / "ponder").glob("*.py")):
        yield importlib.import_module(f"ponder.{path.stem}")


def main():
    lang = read_lang()
    for s in scenes():
        out = ASSETS / f"ponder/{s.SCENE}.nbt"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(structure(s.SIZE, s.blocks()))
        lang[f"fundamentals.ponder.{s.SCENE}.header"] = s.HEADER
        for i, text in enumerate(s.TEXTS, 1):
            lang[f"fundamentals.ponder.{s.SCENE}.text_{i}"] = text
        name = "".join(w.capitalize() for w in s.SCENE.split("_")) + "PonderText"
        (JAVA / f"client/ponder/{name}.java").write_text("package ai.gsmc.fundamentals.client.ponder;\n\n// Written by tools/build_ponder.py; edit the words in tools/ponder/" + s.SCENE + ".py.\n"
                        f"public final class {name} {{\n\n    public static final String HEADER = " + json.dumps(s.HEADER) + ";\n"
                        "    public static final String[] TEXTS = {\n" + "".join(f"            {json.dumps(t)},\n" for t in s.TEXTS)
                        + f"    }};\n\n    private {name}() {{}}\n}}\n", encoding="utf-8")
        print(f"ponder scene {s.SCENE}: {len(s.TEXTS)} texts")
    write_lang(lang)


if __name__ == "__main__":
    main()
