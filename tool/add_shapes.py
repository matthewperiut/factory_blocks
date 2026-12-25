#!/usr/bin/env python3
"""Writes the stonecutter recipes and the stairs/slab assets and data.

Run with a Minecraft client jar (stairs blockstates are copied from vanilla oak stairs):
    python3 tool/add_shapes.py path/to/minecraft-client.jar
"""
import json, re, sys, zipfile
from pathlib import Path

RES = Path(__file__).resolve().parent.parent / "common/src/main/resources"
ASSETS, DATA = RES / "assets/factory_blocks", RES / "data/factory_blocks"
REGISTER = RES.parent / "java/com/periut/factoryblocks/block/RegisterBlocks.java"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def recipe(name, value):
    write(DATA / "recipe" / f"{name}.json", value)


def stonecut(name, ingredient, result, count=1):
    recipe(name, {"type": "minecraft:stonecutting", "ingredient": ingredient,
                  "result": {"id": result, "count": count}})


def drops(name, **entry):
    pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"factory_blocks:{name}", **entry}]}
    if not entry:
        pool["condition"] = {"type": "minecraft:survives_explosion"}
    write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [pool]})


source = REGISTER.read_text()
full = re.findall(r'addFactoryBlock\("(\w+)", Type\.\w+', source)
shaped = re.findall(r'addFactoryBlock\("(\w+)", Type\.base\)', source)
stairs_state = zipfile.ZipFile(sys.argv[1]).read("assets/minecraft/blockstates/oak_stairs.json").decode()
lang_path = ASSETS / "lang/en_us.json"
lang = json.loads(lang_path.read_text(encoding="utf-8"))

for name in full:
    stonecut(f"stonecutting/{name}", "#factory_blocks:factory", f"factory_blocks:{name}")

for name in shaped:
    model = json.loads((ASSETS / f"models/block/{name}.json").read_text())["textures"]
    textures = {face: model.get("all") or model.get(face) or model["end"] for face in ("bottom", "side", "top")}
    stairs, slab, base = f"{name}_stairs", f"{name}_slab", f"factory_blocks:{name}"

    for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
        write(ASSETS / f"models/block/{stairs}{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": textures})
    write(ASSETS / f"blockstates/{stairs}.json",
          json.loads(stairs_state.replace("minecraft:block/oak_stairs", f"factory_blocks:block/{stairs}")))
    for suffix, parent in (("", "slab"), ("_top", "slab_top")):
        write(ASSETS / f"models/block/{slab}{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": textures})
    write(ASSETS / f"models/block/{slab}_double.json", {"parent": f"factory_blocks:block/{name}"})
    write(ASSETS / f"blockstates/{slab}.json", {"variants": {
        f"type={kind}": {"model": f"factory_blocks:block/{slab}{suffix}"}
        for kind, suffix in (("bottom", ""), ("top", "_top"), ("double", "_double"))}})
    for block in (stairs, slab):
        write(ASSETS / f"items/{block}.json", {"model": {"type": "minecraft:model", "model": f"factory_blocks:block/{block}"}})
        title = "Factory Block " + ("Stairs" if block == stairs else "Slab")
        lang[f"block.factory_blocks.{block}"] = lang[f"item.factory_blocks.{block}"] = title

    drops(stairs)
    drops(slab, modifier=[{"type": "minecraft:set_count", "count": 2, "condition": {
        "type": "minecraft:match_block", "blocks": f"factory_blocks:{slab}", "state": {"type": "double"}}},
        {"type": "minecraft:explosion_decay"}])
    for block, pattern, count in ((stairs, ["#  ", "## ", "###"], 4), (slab, ["###"], 6)):
        recipe(f"crafting/{block}", {"type": "minecraft:crafting_shaped", "category": "building",
                                     "key": {"#": base}, "pattern": pattern,
                                     "result": {"id": f"factory_blocks:{block}", "count": count}})
    stonecut(f"stonecutting/{stairs}", base, f"factory_blocks:{stairs}")
    stonecut(f"stonecutting/{slab}", base, f"factory_blocks:{slab}", 2)

for kind in ("stairs", "slab"):
    values = {"values": [f"factory_blocks:{n}_{kind}" for n in shaped]}
    tag = "stairs" if kind == "stairs" else "slabs"
    for registry in ("block", "item"):
        write(RES / f"data/minecraft/tags/{registry}/{tag}.json", values)

pickaxe_path = RES / "data/minecraft/tags/block/mineable/pickaxe.json"
pickaxe = json.loads(pickaxe_path.read_text())
pickaxe["values"] += [f"factory_blocks:{n}_{k}" for n in shaped for k in ("stairs", "slab")
                      if f"factory_blocks:{n}_{k}" not in pickaxe["values"]]
write(pickaxe_path, pickaxe)
write(lang_path, lang)
print(len(full), "stonecutting,", len(shaped), "stairs and slabs")
