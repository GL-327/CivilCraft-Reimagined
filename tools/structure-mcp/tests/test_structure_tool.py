import json
import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from structure_tool.checks import run_checks  # noqa: E402
from structure_tool.commands import export_commands  # noqa: E402
from structure_tool.render import render_views  # noqa: E402
from structure_tool.spec import build_grid, load_spec  # noqa: E402

BASE_OPS = [
    {"op": "hollow", "box": [0, 0, 0, 8, 5, 8], "block": "main"},
    {"op": "fill", "box": [1, 0, 1, 7, 0, 7], "block": "floor"},
    {"op": "fill", "box": [0, 1, 3, 0, 2, 5], "block": "air"},
    {"op": "fill", "box": [8, 1, 3, 8, 2, 5], "block": "air"},
]


def make_spec(tmp_path, **overrides):
    data = {
        "name": "test",
        "size": [9, 6, 9],
        "palette": {
            "main": "minecraft:stone_bricks",
            "floor": "minecraft:polished_deepslate",
            "light": "minecraft:lantern",
        },
        "ops": list(BASE_OPS),
        "entrances": [[0, 1, 4], [8, 1, 4]],
        "boss": {"spawn": [4, 1, 4], "radius": 1, "min_headroom": 3},
        "rules": {},
    }
    data.update(overrides)
    path = tmp_path / "spec.json"
    path.write_text(json.dumps(data), encoding="utf-8")
    return path


def check_named(report, name):
    return next(c for c in report["checks"] if c["name"] == name)


def run(path):
    spec = load_spec(path)
    return run_checks(spec, build_grid(spec))


def test_base_structure_passes(tmp_path):
    report = run(make_spec(tmp_path))
    assert report["verdict"] == "pass", report


def test_floating_block_fails(tmp_path):
    ops = BASE_OPS + [{"op": "set", "pos": [4, 3, 4], "block": "main"}]
    report = run(make_spec(tmp_path, ops=ops))
    assert check_named(report, "floating")["status"] == "fail"
    assert report["verdict"] == "fail"


def test_sealed_entrance_fails(tmp_path):
    ops = [op for op in BASE_OPS if op["block"] != "air"]
    report = run(make_spec(tmp_path, ops=ops))
    assert check_named(report, "routes")["status"] == "fail"


def test_low_ceiling_fails_boss_headroom(tmp_path):
    report = run(make_spec(tmp_path, boss={"spawn": [4, 1, 4], "radius": 1, "min_headroom": 9}))
    assert check_named(report, "boss headroom")["status"] == "fail"


def test_too_many_materials_fails(tmp_path):
    palette = {f"m{i}": f"minecraft:block_{i}" for i in range(6)}
    ops = [{"op": "set", "pos": [i, 0, 0], "block": f"m{i}"} for i in range(6)]
    report = run(make_spec(tmp_path, palette=palette, ops=ops, size=[9, 6, 9]))
    assert check_named(report, "materials")["status"] == "fail"


def test_lit_zone_with_no_light_warns(tmp_path):
    zones = {"room": {"box": [1, 1, 1, 7, 4, 7], "lit": True}}
    report = run(make_spec(tmp_path, zones=zones))
    assert check_named(report, "zones")["status"] == "warn"


@pytest.mark.parametrize("name", ["../escape", "a/b", "x y", "", "a" * 65])
def test_unsafe_structure_name_is_refused(tmp_path, name):
    with pytest.raises(ValueError, match="structure name"):
        load_spec(make_spec(tmp_path, name=name))


@pytest.mark.parametrize("block", ["stone\nsetblock 0 0 0 minecraft:tnt", "minecraft:stone bricks", "Stone"])
def test_unsafe_block_id_is_refused(tmp_path, block):
    with pytest.raises(ValueError, match="block id"):
        load_spec(make_spec(tmp_path, palette={"main": block}))


def test_out_of_bounds_op_is_refused(tmp_path):
    ops = [{"op": "fill", "box": [0, 0, 0, 9, 0, 0], "block": "main"}]
    with pytest.raises(ValueError, match="outside"):
        build_grid(load_spec(make_spec(tmp_path, ops=ops)))


def test_export_splits_large_fills(tmp_path):
    ops = [{"op": "fill", "box": [0, 0, 0, 63, 19, 63], "block": "floor"}]
    spec = load_spec(make_spec(tmp_path, size=[64, 20, 64], ops=ops, entrances=[], boss=None))
    out = export_commands(spec, tmp_path / "out.mcfunction")
    lines = [line for line in out.read_text(encoding="utf-8").splitlines() if line.startswith("fill")]
    assert len(lines) > 1
    for line in lines:
        x1, y1, z1, x2, y2, z2 = (int(v) for v in line.split()[1:7])
        assert (x2 - x1 + 1) * (y2 - y1 + 1) * (z2 - z1 + 1) <= 32_768


def test_export_hollow_uses_hollow_mode(tmp_path):
    spec = load_spec(make_spec(tmp_path))
    out = export_commands(spec, tmp_path / "out.mcfunction")
    text = out.read_text(encoding="utf-8")
    assert "fill 0 0 0 8 5 8 minecraft:stone_bricks hollow" in text


def test_render_writes_four_views(tmp_path):
    spec = load_spec(make_spec(tmp_path))
    images = render_views(spec, build_grid(spec), tmp_path / "renders")
    assert set(images) == {"top", "iso", "section", "elevation"}
    for path in images.values():
        assert Path(path).stat().st_size > 0


def test_block_under_a_ceiling_hangs_from_it(tmp_path):
    ops = BASE_OPS + [{"op": "set", "pos": [4, 4, 4], "block": "light"}]
    report = run(make_spec(tmp_path, ops=ops))
    assert check_named(report, "floating")["status"] == "pass"


def test_shapes_and_variants_of_one_block_are_one_material(tmp_path):
    palette = {
        "a": "minecraft:stone_bricks",
        "b": "minecraft:mossy_stone_bricks",
        "c": "minecraft:stone_brick_stairs[facing=north,half=top]",
        "d": "minecraft:stone_brick_slab[type=top]",
        "e": "minecraft:cracked_stone_bricks",
        "f": "minecraft:stone_brick_wall",
        "g": "minecraft:spruce_planks",
        "h": "minecraft:stripped_spruce_log",
        "i": "minecraft:spruce_fence",
    }
    ops = [{"op": "set", "pos": [i, 0, 0], "block": role} for i, role in enumerate(palette)]
    report = run(make_spec(tmp_path, palette=palette, ops=ops))
    materials = check_named(report, "materials")
    assert materials["status"] == "pass"
    assert materials["detail"].startswith("2 materials in 9 blocks")


def test_too_many_blocks_fails_even_in_few_materials(tmp_path):
    palette = {f"m{i}": f"minecraft:oak_stairs[facing=north,half={half},shape={shape}]" for i, (half, shape) in enumerate(
        (h, s) for h in ("top", "bottom") for s in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"))}
    palette.update({f"n{i}": f"minecraft:oak_{part}" for i, part in enumerate(("planks", "log", "slab", "fence", "trapdoor", "door", "button"))})
    ops = [{"op": "set", "pos": [i % 9, 0, i // 9], "block": role} for i, role in enumerate(palette)]
    report = run(make_spec(tmp_path, palette=palette, ops=ops, rules={"max_blocks": 16}))
    assert check_named(report, "materials")["status"] == "fail"


def test_unsafe_block_state_is_refused(tmp_path):
    with pytest.raises(ValueError, match="block id"):
        load_spec(make_spec(tmp_path, palette={"main": "minecraft:oak_stairs[facing=north] run say hi"}))
