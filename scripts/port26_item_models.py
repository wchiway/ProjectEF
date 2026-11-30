#!/usr/bin/env python3
"""Migrate ProjectE item model overrides to Minecraft 26.1 item definitions.

By default this performs a read-only validation/dry run. Pass --apply to write
assets/projecte/items/*.json and remove migrated legacy `overrides` members.
Use --check to fail if resources are missing or would require migration.
"""

from __future__ import annotations

import argparse
import itertools
import json
import re
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/datagen/generated/assets/projecte"
RESOURCE_ASSETS = ROOT / "src/main/resources/assets/projecte"
ITEMS_SOURCE = ROOT / "src/main/java/moze_intel/projecte/gameObjs/registries/PEItems.java"
BLOCKS_SOURCE = ROOT / "src/main/java/moze_intel/projecte/gameObjs/registries/PEBlocks.java"
KLEIN_SOURCE = ROOT / "src/main/java/moze_intel/projecte/gameObjs/items/KleinStar.java"

# Armor inventory icons use material selectors; worn equipment assets are separate.
EQUIPMENT_IDS = {
    f"{prefix}_{part}"
    for prefix in ("dm", "rm", "gem")
    for part in ("helmet", "chestplate", "leggings", "boots")
}
SUPPORTED_PROPERTIES = {"projecte:active", "projecte:mode"}


def read_json(path: Path) -> dict[str, Any]:
    with path.open(encoding="utf-8") as stream:
        value = json.load(stream)
    if not isinstance(value, dict):
        raise ValueError(f"JSON root must be an object: {path.relative_to(ROOT)}")
    return value


def registered_item_ids() -> set[str]:
    item_source = ITEMS_SOURCE.read_text(encoding="utf-8")
    block_source = BLOCKS_SOURCE.read_text(encoding="utf-8")
    klein_source = KLEIN_SOURCE.read_text(encoding="utf-8")

    ids = set(re.findall(r'ITEMS\.register\w*\("([a-z0-9_]*)"', item_source))
    ids.discard("")
    ids.discard("klein_star_")  # The suffix is supplied by KleinTier.name.
    ids.update(
        f"{color}_alchemical_bag"
        for color in (
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black",
        )
    )
    ids.update(
        f"klein_star_{name}"
        for name in re.findall(r'^\s*[A-Z]+\("([a-z]+)"', klein_source, flags=re.MULTILINE)
    )

    # Block registration helpers receive the item ID as their first string argument.
    ids.update(
        re.findall(
            r'(?:BLOCKS\.register\w*|register(?:FuelBlock|Collector|Condenser|Relay|Explosive|Furnace|MatterBlock))\("([a-z0-9_]+)"',
            block_source,
        )
    )
    return ids


def model_ref(identifier: str) -> dict[str, str]:
    return {"type": "minecraft:model", "model": identifier}


def nested_model(identifier: str) -> dict[str, str]:
    return {"type": "minecraft:model", "model": identifier}


def compile_overrides(overrides: list[dict[str, Any]], dimensions: list[str], fallback_id: str) -> dict[str, Any]:
    """Compile ordered >= predicates into nested range_dispatch nodes.

    At each leaf, the last legacy override matching all thresholds wins,
    retaining the old override list's precedence when several predicates apply.
    """
    if not dimensions:
        return nested_model(overrides[-1]["model"] if overrides else fallback_id)

    prop = dimensions[0]
    thresholds = sorted({float(entry["predicate"][prop]) for entry in overrides if prop in entry["predicate"]})
    if not thresholds:
        return compile_overrides(overrides, dimensions[1:], fallback_id)

    def eligible_at(value: float | None) -> list[dict[str, Any]]:
        eligible: list[dict[str, Any]] = []
        for entry in overrides:
            required = entry["predicate"].get(prop)
            if required is None or (value is not None and float(required) <= value):
                remainder = dict(entry)
                remainder["predicate"] = {key: threshold for key, threshold in entry["predicate"].items() if key != prop}
                eligible.append(remainder)
        return eligible

    fallback_rules = eligible_at(None)
    fallback = compile_overrides(fallback_rules, dimensions[1:], fallback_id)
    entries = []
    for threshold in thresholds:
        selected_rules = eligible_at(threshold)
        entries.append({
            "threshold": threshold,
            "model": compile_overrides(selected_rules, dimensions[1:], fallback_id),
        })

    return {
        "type": "minecraft:range_dispatch",
        "property": prop,
        "entries": entries,
        "fallback": fallback,
    }


def evaluate_dispatch(node: dict[str, Any], values: dict[str, float]) -> str:
    if node["type"] == "minecraft:model":
        return node["model"]
    value = values[node["property"]]
    selected = node.get("fallback")
    for entry in sorted(node["entries"], key=lambda row: row["threshold"]):
        if entry["threshold"] <= value:
            selected = entry["model"]
        else:
            break
    if selected is None:
        raise ValueError(f"range_dispatch lacks a fallback for {node['property']}")
    return evaluate_dispatch(selected, values)


def evaluate_legacy(overrides: list[dict[str, Any]], values: dict[str, float], fallback_id: str) -> str:
    selected = fallback_id
    for entry in overrides:
        if all(values.get(prop, 0.0) >= float(threshold) for prop, threshold in entry["predicate"].items()):
            selected = entry["model"]
    return selected


def legacy_base_id(model: dict[str, Any], item_id: str, overrides: list[dict[str, Any]]) -> str:
    meaningful_base = any(key in model for key in ("parent", "textures", "elements", "gui_light", "display"))
    if meaningful_base:
        return f"projecte:item/{item_id}"
    return overrides[0]["model"] if overrides else f"projecte:item/{item_id}"


def validate_dynamic_semantics(
    item_id: str, overrides: list[dict[str, Any]], dispatch: dict[str, Any], fallback_id: str,
) -> None:
    props = sorted({key for entry in overrides for key in entry["predicate"]})
    points: dict[str, list[float]] = {}
    for prop in props:
        thresholds = sorted({float(entry["predicate"][prop]) for entry in overrides if prop in entry["predicate"]})
        samples = {0.0, -1.0, *(thresholds), *(threshold + 0.5 for threshold in thresholds)}
        points[prop] = sorted(samples)
    for combination in itertools.product(*(points[prop] for prop in props)):
        values = dict(zip(props, combination, strict=True))
        old_model = evaluate_legacy(overrides, values, fallback_id)
        new_model = evaluate_dispatch(dispatch, values)
        if old_model != new_model:
            raise ValueError(f"{item_id}: dynamic rule mismatch at {values}: {old_model} != {new_model}")


def render_json(value: dict[str, Any]) -> str:
    return json.dumps(value, ensure_ascii=False, indent=2) + "\n"


def validate_model_references() -> list[str]:
    errors: list[str] = []
    for path in sorted((ASSETS / "models/item").glob("*.json")):
        try:
            model = read_json(path)
        except (OSError, json.JSONDecodeError, ValueError) as exc:
            errors.append(str(exc))
            continue
        parent = model.get("parent")
        if isinstance(parent, str) and parent.startswith("projecte:"):
            target = ASSETS / "models" / f"{parent.split(':', 1)[1]}.json"
            if not target.is_file():
                errors.append(f"{path.relative_to(ROOT)}: missing parent {parent}")
        for name, texture in model.get("textures", {}).items():
            if not isinstance(texture, str) or texture.startswith("#"):
                continue
            namespace, _, asset_path = texture.partition(":")
            if not _:
                namespace, asset_path = "minecraft", texture
            if namespace == "projecte":
                candidates = [
                    ASSETS / "textures" / f"{asset_path}.png",
                    RESOURCE_ASSETS / "textures" / f"{asset_path}.png",
                ]
                if not any(target.is_file() for target in candidates):
                    errors.append(f"{path.relative_to(ROOT)}: missing texture {texture} ({name})")
    return errors


def armor_definition(item_id: str, model: dict[str, Any], writes: dict[Path, str]) -> dict[str, Any]:
    # Confirmed against 26.1's assets/minecraft/items/diamond_helmet.json.
    materials = ("quartz", "iron", "netherite", "redstone", "copper", "gold",
                 "emerald", "diamond", "lapis", "amethyst", "resin")
    old_materials = set()
    for entry in model["overrides"]:
        match = re.fullmatch(rf"projecte:item/{re.escape(item_id)}_([a-z]+)_trim", entry["model"])
        if not match or set(entry["predicate"]) != {"minecraft:trim_type"}:
            raise ValueError(f"{item_id}: unsupported armor trim override {entry}")
        old_materials.add(match.group(1))
    if old_materials != set(materials) - {"resin"}:
        raise ValueError(f"{item_id}: unexpected legacy trim materials {sorted(old_materials)}")
    # Resin is a vanilla 26.1 trim material that was absent from the old generated models.
    resin_path = ASSETS / "models/item" / f"{item_id}_resin_trim.json"
    resin = read_json(ASSETS / "models/item" / f"{item_id}_quartz_trim.json")
    resin["textures"]["layer1"] = resin["textures"]["layer1"].replace("_quartz", "_resin")
    writes[resin_path] = render_json(resin)
    return {"model": {
        "type": "minecraft:select",
        "property": "minecraft:trim_material",
        "cases": [{"when": f"minecraft:{material}",
                   "model": model_ref(f"projecte:item/{item_id}_{material}_trim")} for material in materials],
        "fallback": model_ref(f"projecte:item/{item_id}"),
    }}


def validate_definition(node: Any, planned: dict[Path, str]) -> None:
    if not isinstance(node, dict):
        raise ValueError(f"item model node must be an object: {node!r}")
    kind = node.get("type")
    if kind == "minecraft:model":
        identifier = node["model"]
        if not isinstance(identifier, str) or not identifier.startswith("projecte:"):
            raise ValueError(f"unexpected item model reference {identifier!r}")
        target = ASSETS / "models" / f"{identifier.split(':', 1)[1]}.json"
        if not target.is_file() and target not in planned:
            raise ValueError(f"missing item definition model {identifier}")
    elif kind == "minecraft:range_dispatch":
        if node["property"] not in SUPPORTED_PROPERTIES or not node["entries"]:
            raise ValueError(f"invalid range selector: {node}")
        thresholds = [entry["threshold"] for entry in node["entries"]]
        if thresholds != sorted(set(thresholds)):
            raise ValueError(f"range thresholds must be unique and sorted: {thresholds}")
        for entry in node["entries"]:
            validate_definition(entry["model"], planned)
        validate_definition(node["fallback"], planned)
    elif kind == "minecraft:select":
        if node["property"] != "minecraft:trim_material":
            raise ValueError(f"unexpected select property {node['property']}")
        cases = node["cases"]
        if len(cases) != 11 or len({case["when"] for case in cases}) != 11:
            raise ValueError("armor must cover all eleven vanilla 26.1 trim materials")
        for case in cases:
            validate_definition(case["model"], planned)
        validate_definition(node["fallback"], planned)
    else:
        raise ValueError(f"unsupported item definition node: {kind}")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    action = parser.add_mutually_exclusive_group()
    action.add_argument("--apply", action="store_true", help="write migrated item definitions and model files")
    action.add_argument("--check", action="store_true", help="fail if generated resources differ or are missing")
    args = parser.parse_args()

    ids = registered_item_ids()
    models_dir = ASSETS / "models/item"
    output_dir = ASSETS / "items"
    missing_models = sorted(item_id for item_id in ids if not (models_dir / f"{item_id}.json").is_file())
    if missing_models:
        print("Missing item model files for registered IDs: " + ", ".join(missing_models), file=sys.stderr)
        return 1

    all_ids = sorted(ids)
    writes: dict[Path, str] = {}
    dynamic_checks: list[tuple[str, list[dict[str, Any]], dict[str, Any], str]] = []
    preserved_dynamic = 0

    for item_id in all_ids:
        model_path = models_dir / f"{item_id}.json"
        definition_path = output_dir / f"{item_id}.json"
        model = read_json(model_path)
        overrides = model.get("overrides")
        existing_definition = read_json(definition_path) if definition_path.is_file() else None
        existing_model = existing_definition.get("model") if existing_definition else None

        if overrides is None and isinstance(existing_model, dict) and existing_model.get("type") in {
            "minecraft:range_dispatch", "minecraft:select",
        }:
            # Retain dynamic definitions after removing the legacy overrides.
            definition = existing_definition
            preserved_dynamic += 1
        elif overrides is not None and item_id in EQUIPMENT_IDS:
            definition = armor_definition(item_id, model, writes)
            del model["overrides"]
            writes[model_path] = render_json(model)
        elif overrides is not None:
            if not isinstance(overrides, list) or not overrides:
                raise ValueError(f"{model_path.relative_to(ROOT)}: overrides must be a non-empty array")
            props = {key for entry in overrides for key in entry.get("predicate", {})}
            unsupported = sorted(props - SUPPORTED_PROPERTIES)
            if unsupported:
                raise ValueError(f"{model_path.relative_to(ROOT)}: unsupported predicates {unsupported}")
            ordered_props = [prop for prop in ("projecte:active", "projecte:mode") if prop in props]
            fallback_id = legacy_base_id(model, item_id, overrides)
            dispatch = compile_overrides(overrides, ordered_props, fallback_id)
            validate_dynamic_semantics(item_id, overrides, dispatch, fallback_id)
            del model["overrides"]
            writes[model_path] = render_json(model)
            definition = {"model": dispatch}
            dynamic_checks.append((item_id, overrides, dispatch, fallback_id))
        else:
            definition = {"model": model_ref(f"projecte:item/{item_id}")}
        writes[definition_path] = render_json(definition)

    for item_id in all_ids:
        path = output_dir / f"{item_id}.json"
        validate_definition(json.loads(writes[path])["model"], writes)
    errors = validate_model_references()
    if errors:
        print("Model/texture reference errors:", file=sys.stderr)
        print("\n".join(f"  {error}" for error in errors), file=sys.stderr)
        return 1

    print(f"Registered item and BlockItem IDs: {len(ids)}")
    print(f"Item definitions to write: {len(ids)}")
    print(f"Legacy dynamic models to migrate: {len(dynamic_checks)}")
    print(f"Existing dynamic definitions preserved: {preserved_dynamic}")
    print(f"Armor item definitions: {len(ids & EQUIPMENT_IDS)} (eleven trim material cases each)")
    print("Dynamic predicate truth tables: PASS")
    print("Item definition model and existing model parent/texture references: PASS")
    pending = {path: content for path, content in writes.items()
               if not path.is_file() or path.read_text(encoding="utf-8") != content}
    if args.check:
        if pending:
            print(f"Resource migration required for {len(pending)} files; run with --apply.", file=sys.stderr)
            return 1
        print("Generated item resources are current: PASS")
    elif args.apply:
        output_dir.mkdir(parents=True, exist_ok=True)
        for path, content in pending.items():
            path.write_text(content, encoding="utf-8", newline="\n")
        print(f"Wrote {len(pending)} changed files.")
    else:
        print("Dry run only; pass --apply to write resources.")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except (OSError, json.JSONDecodeError, ValueError) as exc:
        print(exc, file=sys.stderr)
        raise SystemExit(1)
