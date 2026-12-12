#!/usr/bin/env python3
"""Verify platform release artifacts without loading Minecraft (Python 3.11+)."""

import argparse
import hashlib
from io import BytesIO
import json
from pathlib import Path
import re
import struct
import tomllib
from zipfile import BadZipFile, ZipFile


def properties(path):
    """Read the UTF-8 Java Properties subset emitted by scaffold.py."""
    result = {}
    for line in re.split(r"\r\n|\n|\r", path.read_text(encoding="utf-8")):
        if not line.strip() or line.lstrip().startswith(("#", "!")):
            continue
        key, separator, value = line.partition("=")
        if not separator or (len(line) - len(line.rstrip("\\"))) % 2 == 1:
            raise ValueError(f"Unsupported property syntax in {path}: {key}")
        def decode(match):
            token = match[1]
            return chr(int(token[1:], 16)) if token.startswith("u") else {"n": "\n", "r": "\r", "t": "\t", "f": "\f"}.get(token, token)
        result[key.strip()] = re.sub(r"\\(u[0-9a-fA-F]{4}|.)", decode, value)
    return result


def require(condition, message):
    if not condition:
        raise ValueError(message)


def verify_creature_advancements(project, archive, target, mod_id):
    reference = project / "platforms/neoforge-1.21.1/src"
    directory = f"data/{mod_id}/advancement"
    source_tree = reference / "creatureAdvancements/resources" / directory / "creatures"
    expected = {f"creatures/{path.name}": json.loads(path.read_bytes()) for path in source_tree.glob("*.json")}
    require("creatures/root.json" in expected, "Missing Among Creatures source root")
    meat = "husbandry/juicy_meat.json"
    expected[meat] = json.loads((reference / "main/resources" / directory / meat).read_bytes())
    legacy = target == "forge-1.20.1"
    if legacy:
        directory += "s"
    packaged = {name.removeprefix(directory + "/") for name in archive.namelist()
                if name.startswith(f"{directory}/creatures/") and name.endswith(".json")}
    require(packaged == set(expected) - {meat}, f"{target} ships a different Among Creatures tree")
    translations = {}
    for locale in ("en_us", "zh_cn"):
        lang = f"assets/{mod_id}/lang/{locale}.json"
        translations[locale] = (json.loads((reference / "main/resources" / lang).read_bytes()),
                                json.loads(archive.read(lang)))
    for name, source in expected.items():
        display = source["display"]
        background = display.get("background")
        if target in ("fabric-1.21.11", "fabric-26.3", "fabric-26.4", "neoforge-26.1.2") and background and background.endswith(".png"):
            namespace, separator, path = background.rpartition(":")
            if path.startswith("textures/"):
                display["background"] = f"{namespace}{separator}{path.removeprefix('textures/').removesuffix('.png')}"
        if legacy:
            icon = display["icon"]
            icon["item"] = icon.pop("id")
            for criterion in source["criteria"].values():
                if criterion["trigger"] == "minecraft:inventory_changed":
                    for predicate in criterion.get("conditions", {}).get("items", ()):
                        items = predicate.get("items")
                        if isinstance(items, str):
                            if items.startswith("#"):
                                predicate["tag"] = predicate.pop("items")[1:]
                            else:
                                predicate["items"] = [items]
        require(json.loads(archive.read(f"{directory}/{name}")) == source,
                f"{target} advancement differs: {name}")
        for field in ("title", "description"):
            key = display[field]["translate"]
            for locale, (original, packaged_text) in translations.items():
                require(original.get(key) and packaged_text.get(key) == original[key],
                        f"{target} {locale} advancement translation differs: {key}")


def verify_field_guide(project, archive, target, enabled):
    shared = project / "common/src/fieldGuide/resources"
    modern = shared.parent / "modernResources"
    modern_assets = [source for source in modern.rglob("*") if source.is_file()]
    catalog = "assets/yagens_mobs/patchouli_books/field_guide/en_us/entries/catalog.json"
    archive_entries = set(archive.namelist())
    for source in modern_assets:
        name = source.relative_to(modern).as_posix()
        if enabled and target in ("fabric-1.21.11", "neoforge-26.1.2"):
            require(name in archive_entries and archive.read(name) == source.read_bytes(),
                    f"{target} differs from the modern field guide: {name}")
        else:
            require(name not in archive_entries, f"{target} ships an unused modern field guide asset: {name}")
    if not enabled:
        require(catalog not in archive_entries, f"{target} ships a catalog without a reader")
        return

    roster = "yagen/waitmydawn/yagens_mobs/guide/species.txt"
    entry_directory = catalog.rsplit("/", 1)[0] + "/"
    photographs = "assets/yagens_mobs/textures/gui/field_guide/"
    require(not any(name.startswith(photographs) for name in archive.namelist()),
            f"{target} ships obsolete field guide plates")
    for source in shared.rglob("*"):
        if source.is_file():
            name = source.relative_to(shared).as_posix()
            if name != roster and not name.startswith((photographs, entry_directory)):
                require(archive.read(name) == source.read_bytes(), f"{target} differs from shared field guide: {name}")
    catalog_target = "neoforge-1.21.1" if target == "neoforge-26.1.2" else target
    sources = (shared / roster, project / "platforms" / catalog_target / "src/main/fieldGuide" / roster)
    expected_species = list(dict.fromkeys(
        line.strip() for source in sources if source.is_file()
        for line in source.read_text(encoding="utf-8").splitlines() if line.strip()
    ))
    species = archive.read(roster).decode().splitlines()
    require(bool(species) and species == expected_species, f"{target} invalid species list")
    pages = json.loads(archive.read(catalog))["pages"]
    require([p["offset"] for p in pages] == list(range((len(species) + 5) // 6)), f"{target} catalog pagination")
    for name in species:
        entry = catalog.replace("/catalog.json", f"/{name}.json")
        require(entry in archive.namelist(), f"Missing entry: {name}")
        expected = [dict(type="yagens_mobs:field_plates", species=name, offset=side) for side in (0, 1)]
        require(json.loads(archive.read(entry))["pages"] == expected, f"{target} invalid spread: {name}")


def verify_jar(project, target, jar):
    shared = properties(project / "gradle.properties")
    local = properties(project / "platforms" / target / "gradle.properties")
    loader, minecraft = target.split("-", 1)
    java = int(local["platform_java"])
    root = project / "platforms" / target / "src/main"
    with ZipFile(jar) as archive:
        entries = archive.namelist()
        require(len(entries) == len(set(entries)), f"Duplicate ZIP entries in {jar}")
        require(archive.testzip() is None, f"Corrupt ZIP entry in {jar}")
        verify_creature_advancements(project, archive, target, shared["mod_id"])
        verify_field_guide(project, archive, target, target == "neoforge-26.1.2" or
                           (root / "java/yagen/waitmydawn/yagens_mobs/guide/FieldGuide.java").is_file())
        require(archive.read("LICENSE.md") == (project / "LICENSE.md").read_bytes(), "Embedded license differs")
        for source, version in ((project / "common/src/main", 17), (project / "common/src/minecraft", java), (root, java)):
            for path in (source / "java").rglob("*.java"):
                relative = path.relative_to(source / "java").with_suffix(".class").as_posix()
                require(relative in entries, f"Missing class {relative}")
                bytecode = archive.read(relative)
                require(len(bytecode) >= 8 and bytecode[:4] == b"\xca\xfe\xba\xbe", f"Invalid class {relative}")
                require(struct.unpack(">H", bytecode[6:8])[0] <= version + 44, f"Bytecode target too new: {relative}")
        for path in (project / "common/src/main/resources").rglob("*"):
            if path.is_file():
                relative = path.relative_to(project / "common/src/main/resources").as_posix()
                require(archive.read(relative) == path.read_bytes(), f"Shared resource differs: {relative}")
        models = ("desert_skate", "condroc", "rock_hanger", "bubble_salamander", "velocipod")
        assets = f"assets/{shared['mod_id']}"
        audio = json.loads(archive.read(f"{assets}_audio/sounds.json"))
        for locale in ("en_us", "zh_cn"):
            translations = json.loads(archive.read(f"{assets}/lang/{locale}.json"))
            for event, definition in audio.items():
                require(translations.get(definition["subtitle"]), f"{target} missing {locale} subtitle for {event}")
        gecko_version = local["geckolib_version"]
        gecko_major = int(gecko_version.split(".", 1)[0])
        model_folder = "geckolib/models" if gecko_major >= 5 else "geo"
        bladder = project / "common/src/bladder/resources"
        sheared = "entity/bubble_salamander_sheared.geo.json"
        require(archive.read(f"{assets}/{model_folder}/{sheared}") == (bladder / assets / "geo" / sheared).read_bytes(),
                f"{target} sheared salamander geometry differs")
        for file in (bladder / assets / "textures/block/bladder").glob("rainbow*"):
            require(archive.read(file.relative_to(bladder).as_posix()) == file.read_bytes(),
                    f"{target} animated membrane asset differs: {file.name}")
        legacy = minecraft == "1.20.1"
        modern_items = minecraft in ("1.21.11", "26.1.2", "26.3", "26.4")
        fluid_tag = "fluids" if legacy else "fluid"
        water = json.loads(archive.read(f"data/minecraft/tags/{fluid_tag}/water.json"))
        require(f"{shared['mod_id']}:bladder_medium" in water["values"], f"{target} missing swimming medium")
        loot = "loot_tables" if legacy else "loot_table"
        bladder_loot = f"data/{shared['mod_id']}/{loot}/blocks"
        fixed_colors = {
            "green": "green", "albino": "white", "pink": "pink", "yellow": "yellow",
            "black": "black", "brown": "brown", "red": "red", "blue": "blue", "mixed": "rainbow",
        }
        old_bladder = f"{shared['mod_id']}:air_bladder"
        legacy_table = json.loads(archive.read(f"{bladder_loot}/air_bladder.json"))
        legacy_entries = legacy_table["pools"][0]["entries"]
        compatibility_drops = []
        for coat, color in fixed_colors.items():
            name = f"{color}_air_bladder"
            item = {"type": "minecraft:item", "name": f"{shared['mod_id']}:{name}"}
            compatibility_drops.append({**item, "conditions": [{
                "condition": "minecraft:block_state_property", "block": old_bladder, "properties": {"color": coat},
            }]})
            loot_table = json.loads(archive.read(f"{bladder_loot}/{name}.json"))
            require(loot_table["pools"][0]["entries"] == [item], f"{target} {name} must drop itself")
            require(f"{assets}/blockstates/{name}.json" in entries, f"{target} missing {name} blockstates")
            require(f"{assets}/models/item/{name}.json" in entries, f"{target} missing {name} item model")
            if modern_items:
                require(f"{assets}/items/{name}.json" in entries, f"{target} missing {name} item definition")
        require(legacy_entries == [{"type": "minecraft:alternatives", "children": compatibility_drops}],
                f"{target} legacy bladder loot must preserve color")
        animation_folder = "geckolib/animations" if gecko_major >= 5 else "animations"
        index_path = f"{assets}/kavat/animation_index.json"
        reference = project / "platforms/neoforge-1.21.1/src/main/resources"
        bank = "entity/kavat_library.animation.json"
        for source, packaged in ((index_path, index_path),
                                 (f"{assets}/animations/{bank}", f"{assets}/{animation_folder}/{bank}")):
            require(archive.read(packaged) == (reference / source).read_bytes(),
                    f"Packaged Kavat animation resource differs: {packaged}")
        # Legacy overrides are valid in external packs but would shadow the shared bank in the mod JAR.
        rigs = json.loads(archive.read(index_path))["rigs"]
        for rig in rigs:
            legacy_animation = f"{assets}/{animation_folder}/entity/kavat/{rig}.animation.json"
            require(legacy_animation not in entries, f"Stale full animation set in JAR: {legacy_animation}")
            model = f"{assets}/{model_folder}/entity/kavat/{rig}.geo.json"
            require(model in entries, f"Missing Kavat rig: {model}")
        recipe_folder = "recipes" if minecraft == "1.20.1" else "recipe"
        data = f"data/{shared['mod_id']}"
        nursery = "coral_nursery_bed"
        nursery_id = f"{shared['mod_id']}:{nursery}"
        nursery_assets = reference.parents[1] / "nursery/resources"
        for source in (nursery_assets / assets).rglob("*"):
            if source.is_file():
                relative = source.relative_to(nursery_assets).as_posix()
                require(archive.read(relative) == source.read_bytes(), f"{target} differs from the shared nursery asset: {relative}")
        for class_name in ("CoralNursery", "CoralNurseryBlock"):
            require(f"yagen/waitmydawn/{shared['mod_id']}/entity/coralfish/{class_name}.class" in entries,
                    f"{target} missing {class_name}")
        modern_ingredients = modern_items
        nursery_recipe = json.loads((nursery_assets / data / "recipe" / f"{nursery}.json").read_bytes())
        if modern_ingredients:
            nursery_recipe["key"] = {key: value["item"] for key, value in nursery_recipe["key"].items()}
            require(f"{assets}/items/{nursery}.json" in entries, f"{target} missing nursery item definition")
        if legacy:
            nursery_recipe["result"]["item"] = nursery_recipe["result"].pop("id")
        require(json.loads(archive.read(f"{data}/{recipe_folder}/{nursery}.json")) == nursery_recipe,
                f"{target} nursery recipe differs")
        nursery_loot = "blocks/" + nursery + ".json"
        require(json.loads(archive.read(f"{data}/{loot}/{nursery_loot}")) ==
                json.loads((nursery_assets / data / "loot_table" / nursery_loot).read_bytes()),
                f"{target} nursery loot differs")
        pickaxes = json.loads(archive.read(f"data/minecraft/tags/{'blocks' if legacy else 'block'}/mineable/pickaxe.json"))
        require(any((value["id"] if isinstance(value, dict) else value) == nursery_id for value in pickaxes["values"]),
                f"{target} missing nursery pickaxe tag")
        plate = "hearthclaw_plate"
        plate_assets = reference.parents[1] / "plate/resources"
        for source in (plate_assets / assets).rglob("*"):
            if source.is_file():
                relative = source.relative_to(plate_assets).as_posix()
                require(archive.read(relative) == source.read_bytes(), f"{target} differs from the shared plate asset: {relative}")
        plate_recipe = json.loads(archive.read(f"{data}/{recipe_folder}/{plate}.json"))
        require(plate_recipe["pattern"] == ["QQQ", "QSQ", "QQQ"], f"{target} serving plate shape differs")
        expected_ingredients = {"Q": "minecraft:quartz", "S": f"{shared['mod_id']}:hearthclaw_shell_fragment"}
        ingredients = {key: ingredient.get("item") if isinstance(ingredient, dict) else ingredient
                       for key, ingredient in plate_recipe["key"].items()}
        require(ingredients == expected_ingredients, f"{target} serving plate ingredients differ")
        plate_output = plate_recipe["result"]
        require(plate_output.get("id", plate_output.get("item")) == f"{shared['mod_id']}:{plate}"
                and plate_output.get("count") == 8, f"{target} serving plate output differs")
        plate_registry = f"yagen/waitmydawn/{shared['mod_id']}/entity/hearthclaw/plate/ServingPlates.class"
        require(plate_registry in entries, f"{target} missing serving plate registration")
        if modern_items:
            require(f"{assets}/items/{plate}.json" in entries, f"{target} missing serving plate item definition")
        for path in (reference / data / "recipe").glob("kavat_*.json"):
            require(f"{data}/{recipe_folder}/{path.name}" in entries, f"Missing Kavat recipe: {path.name}")
        require(f"{data}/tags/worldgen/biome/kavat_habitat.json" in entries, "Missing Kavat habitat tag")
        require(f"{assets}/{animation_folder}/block/kavat_incubator.animation.json" in entries,
                "Missing incubator shutter animation")
        for coat in (reference / assets / "textures/entity/kavat").glob("*.png"):
            path = coat.relative_to(reference).as_posix()
            require(archive.read(path) == coat.read_bytes(), f"Packaged Kavat coat differs: {path}")
        require(f"{assets}/{model_folder}/block/kavat_incubator.geo.json" in entries, "Missing incubator model")
        require("assets/xaerominimap/entity/icon/definition/yagens_mobs/kavat.json" in entries,
                "Missing Kavat radar definition")
        if gecko_major >= 5:
            require(f"{assets}/items/kavat_spawn_egg.json" in entries and
                    f"{assets}/textures/item/kavat_spawn_egg.png" in entries, "Missing modern Kavat egg resources")
        for model in models:
            require(f"{assets}/{model_folder}/entity/{model}.geo.json" in entries, f"Missing model {model}")
            require(f"{assets}/{animation_folder}/entity/{model}.animation.json" in entries, f"Missing animation {model}")
            if gecko_major >= 5:
                egg = f"{model}_spawn_egg"
                item_model = f"{assets}/models/item/{egg}.json"
                expected_texture = f"{shared['mod_id']}:item/{egg}"
                require(f"{assets}/items/{egg}.json" in entries and f"{assets}/textures/item/{egg}.png" in entries,
                        f"Missing modern spawn egg definition or texture: {egg}")
                require(json.loads(archive.read(item_model)).get("textures", {}).get("layer0") == expected_texture,
                        f"Invalid spawn egg model: {egg}")
        require("yagens_mobs.mixins.json" in entries, "Missing mixin configuration")
        for config_path in (path for path in entries if path.endswith(".mixins.json")):
            config = json.loads(archive.read(config_path))
            for side in ("mixins", "client", "server"):
                for mixin in config.get(side, []):
                    class_path = (config["package"] + "." + mixin).replace(".", "/") + ".class"
                    require(class_path in entries, f"{config_path} references missing class {class_path}")
        radar_definitions = f"assets/xaerominimap/entity/icon/definition/{shared['mod_id']}/"
        for path in (name for name in entries if name.startswith(radar_definitions) and name.endswith(".json")):
            method = json.loads(archive.read(path)).get("variantMethod")
            if method and method.startswith(shared["mod_group_id"] + "."):
                owner = method.rsplit(".", 1)[0].replace(".", "/") + ".class"
                require(owner in entries, f"{path} references missing radar callback class {owner}")
        if loader == "fabric":
            metadata = json.loads(archive.read("fabric.mod.json"))
            for key, property_key in (("id", "mod_id"), ("version", "mod_version"), ("name", "mod_name"),
                                      ("description", "mod_description"), ("license", "mod_license")):
                require(metadata[key] == shared[property_key], f"Wrong Fabric metadata: {key}")
            require(metadata["authors"] == [shared["mod_authors"]], "Wrong Fabric authors")
            expected = {"minecraft": minecraft, "java": f">={java}", "fabricloader": ">=" + local["loader_version"],
                        "fabric-api": ">=" + local["fabric_api_version"]}
            require(all(metadata["depends"].get(k) == v for k, v in expected.items()), "Wrong Fabric dependency ranges")
            require(metadata["depends"].get("geckolib") == f">={gecko_version} <{gecko_major + 1}",
                    "Wrong GeckoLib API range")
            fabric_templates = (project / "platforms/fabric-26.3/src/main/resources"
                                if target == "fabric-26.4" else root / "resources")
            if (fabric_templates / "yagens_mobs.accesswidener").is_file():
                require(metadata.get("accessWidener") in entries, "Missing Fabric access widener")
            require("yagens_mobs.mixins.json" in metadata.get("mixins", []), "Missing Fabric mixin registration")
            require(not any(path.startswith(f"data/{shared['mod_id']}/neoforge/") for path in entries),
                    "NeoForge biome modifiers are not Fabric runtime resources")
            declared = json.loads((fabric_templates / "fabric.mod.json").read_bytes())
            require(metadata["entrypoints"] == declared["entrypoints"], "Packaged entrypoints differ from source")
            for kind, entrypoints in metadata["entrypoints"].items():
                for entrypoint in entrypoints:
                    class_name = entrypoint if isinstance(entrypoint, str) else entrypoint["value"]
                    class_path = class_name.split("::", 1)[0].replace(".", "/") + ".class"
                    require(class_path in entries, f"Missing {kind} entrypoint {class_name}")
            nested_classes = set()
            for nested in metadata.get("jars", []):
                name = nested["file"]
                require(name in entries and name.startswith("META-INF/jars/") and ".." not in Path(name).parts,
                        f"Missing or unsafe nested JAR: {name}")
                with ZipFile(BytesIO(archive.read(name))) as dependency:
                    nested_classes.update(dependency.namelist())
            require({"com/electronwill/nightconfig/core/Config.class", "com/electronwill/nightconfig/toml/TomlFormat.class"}
                    <= nested_classes, "Fabric config runtime dependencies are not bundled")
        else:
            descriptor = "META-INF/neoforge.mods.toml" if loader == "neoforge" else "META-INF/mods.toml"
            metadata = tomllib.loads(archive.read(descriptor).decode("utf-8"))
            require(metadata["modLoader"] == "javafml", "Wrong FML mod loader")
            mod = next((m for m in metadata["mods"] if m["modId"] == shared["mod_id"]), None)
            require(mod is not None, "Missing FML mod descriptor")
            for key, property_key in (("version", "mod_version"), ("displayName", "mod_name"), ("description", "mod_description")):
                require(mod[key] == shared[property_key], f"Wrong FML metadata: {key}")
            require(metadata["license"] == shared["mod_license"], "Wrong FML license")
            require(metadata["loaderVersion"] == local["fml_range"], "Wrong FML language-loader range")
            dependencies = {value["modId"]: value for value in metadata["dependencies"][shared["mod_id"]]}
            require(dependencies["minecraft"]["versionRange"] == f"[{minecraft}]", "Wrong Minecraft compatibility range")
            require(dependencies[loader]["versionRange"] == local["loader_range"], "Wrong loader compatibility range")
            if loader == "forge":
                require(json.loads(archive.read("pack.mcmeta"))["pack"]["pack_format"] > 0, "Missing Forge resource-pack format")
                require(dependencies["geckolib"]["versionRange"] == f"[{local['geckolib_version']},5)",
                        "Wrong Forge GeckoLib API range")
                mixin_config = json.loads(archive.read("yagens_mobs.mixins.json"))
                require(mixin_config.get("refmap") == "yagens_mobs.refmap.json" and mixin_config["refmap"] in entries,
                        "Missing Forge mixin reference map or registration")
                manifest = archive.read("META-INF/MANIFEST.MF").decode("utf-8")
                require("MixinConfigs: yagens_mobs.mixins.json" in manifest, "Missing Forge mixin manifest entry")
                jars = json.loads(archive.read("META-INF/jarjar/metadata.json"))["jars"]
                extras = next((jar for jar in jars if jar["identifier"]["artifact"] == "mixinextras-forge"), None)
                require(extras and extras["path"] in entries, "Forge MixinExtras runtime is not bundled")
                require(not any(path.startswith(f"data/{shared['mod_id']}/neoforge/") for path in entries),
                        "NeoForge biome modifiers are not Forge runtime resources")
    return {"target": target, "jar": str(jar), "sha256": hashlib.sha256(jar.read_bytes()).hexdigest(), "status": "passed"}


def verify_project(project, targets=None, release=False):
    project = Path(project).resolve()
    matrix = json.loads((project / "gradle/platforms.json").read_text(encoding="utf-8"))
    available = {entry["directory"] for entry in matrix.values()}
    selected = available if targets is None else set(targets)
    require(bool(selected) and selected <= available, "Unknown or empty verification target selection")
    shared = properties(project / "gradle.properties")
    expected = {target: f"{shared['mod_id']}-{target}-{shared['mod_version']}.jar" for target in available}
    if release:
        actual = {path.name for path in (project / "build/libs").glob("*.jar")}
        require(actual == set(expected.values()), f"Root release set differs: expected {sorted(expected.values())}, got {sorted(actual)}")
    results = []
    for target in sorted(selected):
        jar = project / ("build/libs" if release else f"platforms/{target}/build/libs") / expected[target]
        results.append(verify_jar(project, target, jar))
        if release:
            original = project / "platforms" / target / "build/libs" / expected[target]
            require(jar.read_bytes() == original.read_bytes(), f"Root collection differs: {target}")
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--project", type=Path, required=True)
    parser.add_argument("--target", action="append")
    parser.add_argument("--release", action="store_true", help="Verify exact root build/libs set and byte-for-byte collection")
    args = parser.parse_args()
    try:
        print(json.dumps(verify_project(args.project, args.target, args.release), indent=2))
    except (OSError, ValueError, KeyError, TypeError, BadZipFile) as error:
        parser.exit(1, f"Artifact verification failed: {error}\n")


if __name__ == "__main__":
    main()
