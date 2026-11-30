#!/usr/bin/env python3
"""Read-only validation for ProjectE's Minecraft 26.1 data/equipment resources.

Uses only Python's standard library. An optional Minecraft client/merged JAR
provides the expected resource/data pack formats from its version.json.
"""

from __future__ import annotations

import argparse
import json
import sys
import zipfile
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_RESOURCE_FORMAT = (84, 0)
DEFAULT_DATA_FORMAT = (101, 1)
EQUIPMENT_IDS = ("dark_matter", "red_matter", "gem_armor")
EQUIPMENT_LAYERS = {
    "humanoid": "humanoid",
    "humanoid_baby": "humanoid_baby",
    "humanoid_leggings": "humanoid_leggings",
}


def version_pair(value: str) -> tuple[int, int]:
    try:
        major_text, minor_text = value.split(".", maxsplit=1)
        major, minor = int(major_text), int(minor_text)
        if major < 0 or minor < 0:
            raise ValueError
        return major, minor
    except (ValueError, AttributeError) as exc:
        raise argparse.ArgumentTypeError("format must be MAJOR.MINOR, e.g. 101.1") from exc


def read_json(path: Path) -> Any:
    with path.open(encoding="utf-8") as stream:
        return json.load(stream)


def read_minecraft_formats(jar_path: Path) -> tuple[str, tuple[int, int], tuple[int, int]]:
    try:
        with zipfile.ZipFile(jar_path) as archive:
            version = json.loads(archive.read("version.json"))
    except (OSError, KeyError, zipfile.BadZipFile, json.JSONDecodeError) as exc:
        raise ValueError(f"cannot read version.json from Minecraft JAR {jar_path}: {exc}") from exc

    try:
        pack_version = version["pack_version"]
        resource = (int(pack_version["resource_major"]), int(pack_version["resource_minor"]))
        data = (int(pack_version["data_major"]), int(pack_version["data_minor"]))
        game_version = str(version["id"])
    except (KeyError, TypeError, ValueError) as exc:
        raise ValueError(f"Minecraft version.json has no valid pack_version fields: {exc}") from exc
    return game_version, resource, data


def metadata_format(value: Any, field: str, path: Path) -> tuple[int, int]:
    if isinstance(value, int) and not isinstance(value, bool):
        return value, 0
    if (
        isinstance(value, list)
        and len(value) == 2
        and all(isinstance(part, int) and not isinstance(part, bool) for part in value)
    ):
        return value[0], value[1]
    raise ValueError(f"{path}: pack.{field} must be an integer or [major, minor]")


def is_current_ingredient(node: Any) -> bool:
    if isinstance(node, str):
        identifier = node.removeprefix("#")
        return bool(identifier) and ":" in identifier
    if isinstance(node, list):
        return bool(node) and all(is_current_ingredient(item) for item in node)
    if isinstance(node, dict) and node.get("fabric:type") == "fabric:components":
        # Verified against Fabric recipe-api-v1 ComponentsIngredient.Serializer:
        # fabric:type dispatch, base Ingredient.CODEC, components DataComponentPatch.CODEC.
        components = node.get("components")
        if set(node) != {"fabric:type", "base", "components"} or not isinstance(components, dict) or not components:
            return False
        if "minecraft:attribute_modifiers" in components and not isinstance(components["minecraft:attribute_modifiers"], list):
            return False
        if "minecraft:enchantments" in components:
            enchantments = components["minecraft:enchantments"]
            if not isinstance(enchantments, dict) or "levels" in enchantments:
                return False
        return is_current_ingredient(node["base"])
    return False


def check_recipe(path: Path, root: Path) -> tuple[list[str], bool]:
    relative = path.relative_to(root).as_posix()
    try:
        document = read_json(path)
    except (OSError, json.JSONDecodeError) as exc:
        return [f"{relative}: cannot parse recipe JSON: {exc}"], False

    if not isinstance(document, dict):
        return [f"{relative}: recipe root must be an object"], False

    recipe_type = document.get("type")
    problems: list[str] = []
    if recipe_type == "minecraft:crafting_shaped":
        key = document.get("key")
        if not isinstance(key, dict):
            problems.append(f"{relative}: shaped recipe key must be an object")
        else:
            for symbol, ingredient in key.items():
                if not is_current_ingredient(ingredient):
                    problems.append(
                        f"{relative}: key {symbol!r} must use a 26.1 string or Fabric component ingredient; "
                        "legacy {\"item\":...}/{\"tag\":...} objects are rejected"
                    )
        return problems, True

    if recipe_type == "minecraft:crafting_shapeless":
        ingredients = document.get("ingredients")
        if not isinstance(ingredients, list) or not ingredients or not all(map(is_current_ingredient, ingredients)):
            problems.append(
                f"{relative}: ingredients must use 26.1 string or Fabric component ingredients; "
                "legacy {\"item\":...}/{\"tag\":...} objects are rejected"
            )
        return problems, True
    return problems, False


def check_pack_metadata(
    path: Path,
    resource_format: tuple[int, int],
    data_format: tuple[int, int],
    pack_types: tuple[str, ...],
    root: Path,
) -> list[str]:
    relative = path.relative_to(root).as_posix()
    try:
        document = read_json(path)
        pack = document["pack"]
        minimum = metadata_format(pack["min_format"], "min_format", path)
        maximum = metadata_format(pack["max_format"], "max_format", path)
    except (OSError, json.JSONDecodeError, KeyError, TypeError, ValueError) as exc:
        return [f"{relative}: invalid 26.1 pack metadata: {exc}"]

    if minimum > maximum:
        return [f"{relative}: min_format {minimum} is greater than max_format {maximum}"]
    problems = []
    formats = {"resource": resource_format, "data": data_format}
    for kind in pack_types:
        current = formats[kind]
        if not minimum <= current <= maximum:
            problems.append(f"{relative}: format range {minimum}..{maximum} excludes {kind} format {current}")
    return problems


def check_equipment(root: Path) -> tuple[list[str], int, int]:
    errors: list[str] = []
    asset_count = 0
    texture_reference_count = 0
    equipment_root = root / "src/datagen/generated/assets/projecte/equipment"
    texture_root = root / "src/main/resources/assets/projecte/textures/entity/equipment"

    for asset_id in EQUIPMENT_IDS:
        definition_path = equipment_root / f"{asset_id}.json"
        try:
            definition = read_json(definition_path)
            if not isinstance(definition, dict) or not isinstance(definition.get("layers"), dict):
                raise ValueError("expected object containing a layers object")
            layers = definition["layers"]
            asset_count += 1
            for layer_key, texture_directory in EQUIPMENT_LAYERS.items():
                entries = layers.get(layer_key)
                if not isinstance(entries, list) or not entries:
                    raise ValueError(f"layers.{layer_key} must be a non-empty array of objects")
                expected_id = f"projecte:{asset_id}"
                for entry in entries:
                    if not isinstance(entry, dict):
                        raise ValueError(f"layers.{layer_key} entries must be objects")
                    texture_id = entry.get("texture")
                    if texture_id != expected_id:
                        raise ValueError(f"layers.{layer_key} texture is {texture_id!r}; expected {expected_id!r}")
                    texture_reference_count += 1
                    texture_path = texture_root / texture_directory / f"{asset_id}.png"
                    if not texture_path.is_file():
                        errors.append(f"missing equipment texture: {texture_path.relative_to(root).as_posix()}")
        except (OSError, json.JSONDecodeError, KeyError, TypeError, ValueError) as exc:
            errors.append(f"{definition_path.relative_to(root).as_posix()}: invalid equipment asset: {exc}")
    return errors, asset_count, texture_reference_count


def third_party_boundaries(root: Path) -> list[tuple[str, int]]:
    boundary_paths = (
        ("Avaritia custom compressor recipes (third-party codec not validated)", root / "src/main/resources/resourcepacks/avaritia/data"),
        ("Curios data (third-party format/dependency not validated)", root / "src/main/resources/data/curios"),
        ("Trinkets data (third-party format; integration paused)", root / "src/main/resources/data/trinkets"),
        ("EMI assets (integration paused)", root / "src/datagen/generated/assets/emi"),
        ("NeoForge furnace data map (not consumed as a Fabric data map)", root / "src/datagen/generated/data/neoforge/data_maps"),
        ("NeoForge-namespace damage tag (retained resource ID)", root / "src/datagen/generated/data/neoforge/tags"),
    )
    return [
        (label, sum(1 for path in location.rglob("*") if path.is_file()))
        for label, location in boundary_paths
        if location.exists()
    ]


def validate(
    root: Path,
    resource_format: tuple[int, int],
    data_format: tuple[int, int],
    game_version: str,
) -> int:
    errors: list[str] = []
    json_count = 0
    json_roots = (root / "src/datagen/generated", root / "src/main/resources")

    for json_root in json_roots:
        if not json_root.is_dir():
            errors.append(f"missing resource directory: {json_root.relative_to(root)}")
            continue
        for path in json_root.rglob("*.json"):
            json_count += 1
            try:
                read_json(path)
            except (OSError, json.JSONDecodeError) as exc:
                errors.append(f"{path.relative_to(root).as_posix()}: invalid JSON: {exc}")

    recipes_checked = 0
    recipe_root = root / "src/datagen/generated/data/projecte/recipe"
    if recipe_root.is_dir():
        for path in recipe_root.rglob("*.json"):
            recipe_errors, was_standard_recipe = check_recipe(path, root)
            recipes_checked += int(was_standard_recipe)
            errors.extend(recipe_errors)
    else:
        errors.append(f"missing recipe directory: {recipe_root.relative_to(root)}")

    equipment_errors, equipment_assets, texture_references = check_equipment(root)
    errors.extend(equipment_errors)

    metadata_paths = (
        root / "src/datagen/generated/pack.mcmeta",
        root / "src/main/resources/resourcepacks/avaritia/pack.mcmeta",
    )
    for path in metadata_paths:
        if not path.is_file():
            errors.append(f"missing pack metadata: {path.relative_to(root).as_posix()}")
        else:
            pack_root = path.parent
            pack_types = tuple(
                kind
                for kind, directory in (("resource", "assets"), ("data", "data"))
                if (pack_root / directory).is_dir()
            )
            if not pack_types:
                errors.append(f"{pack_root.relative_to(root).as_posix()}: pack has neither assets/ nor data/")
            else:
                print(f"Pack {pack_root.relative_to(root).as_posix()}: validates {', '.join(pack_types)} format(s)")
                errors.extend(check_pack_metadata(path, resource_format, data_format, pack_types, root))

    boundaries = third_party_boundaries(root)
    print(f"Minecraft version: {game_version}")
    print(f"Expected pack formats: resource {resource_format[0]}.{resource_format[1]}, data {data_format[0]}.{data_format[1]}")
    print(f"Checked JSON files: {json_count}; standard crafting recipes: {recipes_checked}")
    print(f"Checked equipment assets: {equipment_assets}; layer texture references: {texture_references}")
    if boundaries:
        print("Unvalidated or non-Fabric resource boundaries:")
        for label, count in boundaries:
            print(f"  - {label}: {count} file(s)")
    else:
        print("Unvalidated or non-Fabric resource boundaries: none detected")

    if errors:
        for error in errors:
            print(f"ERROR: {error}", file=sys.stderr)
        print(f"Resource validation failed with {len(errors)} issue(s).")
        return 1

    print("Resource validation passed.")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=ROOT, help="repository root (defaults to this script's parent)")
    parser.add_argument("--minecraft-jar", type=Path, help="Minecraft JAR containing version.json; use its pack formats")
    parser.add_argument("--resource-format", type=version_pair, help="override/check resource format MAJOR.MINOR")
    parser.add_argument("--data-format", type=version_pair, help="override/check data format MAJOR.MINOR")
    args = parser.parse_args()
    root = args.root.resolve()

    if args.minecraft_jar:
        try:
            game_version, jar_resource, jar_data = read_minecraft_formats(args.minecraft_jar)
        except ValueError as exc:
            parser.error(str(exc))
        if args.resource_format is not None and args.resource_format != jar_resource:
            parser.error("--resource-format conflicts with the Minecraft JAR version.json")
        if args.data_format is not None and args.data_format != jar_data:
            parser.error("--data-format conflicts with the Minecraft JAR version.json")
        resource_format, data_format = jar_resource, jar_data
    else:
        game_version = "unspecified"
        resource_format = args.resource_format or DEFAULT_RESOURCE_FORMAT
        data_format = args.data_format or DEFAULT_DATA_FORMAT

    return validate(root, resource_format, data_format, game_version)


if __name__ == "__main__":
    raise SystemExit(main())
