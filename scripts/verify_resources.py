"""Static resource verification for VanillaPlus.

Covers the task book criteria that "it compiles" cannot prove: every registered
item must have a model, a definition and language entries; every generated
advancement must carry a real criterion; every id a recipe references must
resolve; the shipped jar must contain the resources without datagen caches.

Reference resolution runs against the real Minecraft 26.2 packs from the Loom
cache, so a trimmed or renamed vanilla id (the bug that silently killed the
reforge recipes) fails here instead of at runtime.
"""

import json
import os
import pathlib
import re
import sys
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
GENERATED = ROOT / "src/main/generated"
RESOURCES = ROOT / "src/main/resources"
CLIENT = ROOT / "src/client"
NAMESPACES = ("vanillaplus", "minecraft")
# The Minecraft version the reference index is built from. Read from the
# environment (the gradle task passes project.minecraft_version) so bumping
# the version in gradle.properties cannot strand the gate on a stale path.
MC_VERSION = os.environ.get("MC_VERSION", "26.2")

# Keys whose string values are item ids or "#item-tag" references.
ITEM_KEYS = {"template", "base", "addition", "ingredient", "ingredients", "input", "fuel", "item", "result"}
# Keys whose string values are a trim_pattern registry id.
TRIM_PATTERN_KEYS = {"pattern"}

errors = []
notes = []


def fail(message):
    errors.append(message)


def load_json(path):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        return None
    except json.JSONDecodeError as e:
        fail(f"BAD_JSON {path.relative_to(ROOT)} {e}")
        return None


def our_files(*parts):
    """Every JSON under data/<namespace>/<subpath> in generated and hand-written resources."""
    found = []
    for base in (GENERATED, RESOURCES):
        for namespace in NAMESPACES:
            root = base.joinpath("data", namespace, *parts)
            if root.is_dir():
                found += [p for p in root.rglob("*.json") if ".cache" not in p.as_posix()]
    return found


# ---------------------------------------------------------------- vanilla index
class VanillaIndex:
    """Item ids, item tags and data-driven registry keys taken from the 26.2 packs."""

    def __init__(self, mc_version):
        self.version = mc_version
        cache = pathlib.Path.home() / ".gradle/caches/fabric-loom" / mc_version
        self.available = True
        self.items = set()
        self.tags = set()
        self.registry = {}
        server = load_zip(cache / "minecraft-extracted_server.jar")
        client = load_zip(cache / "minecraft-client.jar")
        if server is None or client is None:
            # A missing pack index must fail the gate, not skip it: the whole
            # point of the reference checks is to catch the renamed/trimmed
            # vanilla id that would otherwise only die at runtime (P1-4,
            # round-12 audit — "checks skipped" once printed RESOURCE_VERIFY_OK).
            self.available = False
            fail(f"VANILLA_PACKS_MISSING no {cache}/minecraft-extracted_server.jar or "
                 f"minecraft-client.jar; the reference checks cannot run against "
                 f"MC {mc_version}. Run a gradle build for that version first or "
                 f"set MC_VERSION.")
            return
        for name in client.namelist():
            if name.startswith("assets/minecraft/items/") and name.endswith(".json"):
                self.items.add("minecraft:" + name[len("assets/minecraft/items/"):-len(".json")])
        self.models = {n for n in client.namelist() if n.startswith("assets/minecraft/models/")}
        self.textures = {n for n in client.namelist() if n.startswith("assets/minecraft/textures/")}
        for name in server.namelist():
            if not name.endswith(".json") or not name.startswith("data/minecraft/"):
                continue
            rest = name[len("data/minecraft/"):-len(".json")]
            parts = rest.split("/")
            if parts[0] == "tags" and len(parts) > 2:
                self.tags.add(f"minecraft:{parts[0]}/{'/'.join(parts[2:])}")
                self.tags.add("minecraft:" + "/".join(parts[1:]))
            elif len(parts) > 1:
                self.registry.setdefault(parts[0], set()).add("minecraft:" + "/".join(parts[1:]))

    def has_item(self, ref):
        return ref in self.items

    def has_item_tag(self, ref):
        return f"minecraft:tags/item/{ref}" in self.tags

    def has_registry(self, registry, ref):
        return ref in self.registry.get(registry, set())


def load_zip(path):
    if not path.is_file():
        return None
    try:
        return zipfile.ZipFile(path)
    except zipfile.BadZipFile:
        return None


VANILLA = VanillaIndex(MC_VERSION)


def our_item_ids():
    ids = set()
    for base in (GENERATED, RESOURCES):
        for namespace in NAMESPACES:
            root = base / "assets" / namespace / "items"
            if root.is_dir():
                ids |= {f"{namespace}:{p.stem}" for p in root.rglob("*.json")}
    return ids


def our_tag_ids():
    ids = set()
    for base in (GENERATED, RESOURCES):
        for namespace in NAMESPACES:
            root = base / "data" / namespace / "tags" / "item"
            if root.is_dir():
                for p in root.rglob("*.json"):
                    ids.add(f"{namespace}:{p.relative_to(root).as_posix()[:-len('.json')]}")
    return ids


def our_registry_ids(registry):
    ids = set()
    for base in (GENERATED, RESOURCES):
        root = base / "data" / "vanillaplus" / registry
        if root.is_dir():
            ids |= {f"vanillaplus:{p.relative_to(root).as_posix()[:-len('.json')]}"
                    for p in root.rglob("*.json")}
    return ids


OUR_ITEMS = our_item_ids()
OUR_TAGS = our_tag_ids()


def resolve_item(ref):
    if ref.startswith("#"):
        tag = ref[1:]
        return VANILLA.has_item_tag(tag) or tag in OUR_TAGS
    return VANILLA.has_item(ref) or ref in OUR_ITEMS or ":" not in ref


def resolve_trim_pattern(ref):
    return VANILLA.has_registry("trim_pattern", ref) or ref in our_registry_ids("trim_pattern")


def walk(node, visit, key=None):
    if isinstance(node, dict):
        for name, value in node.items():
            visit(name, value)
            walk(value, visit, name)
    elif isinstance(node, list):
        for value in node:
            visit(key, value)
            walk(value, visit, key)


def strings(value):
    if isinstance(value, str):
        return [value]
    if isinstance(value, dict):
        return [value["item"]] if isinstance(value.get("item"), str) else (
            [value["id"]] if isinstance(value.get("id"), str) else [])
    return []


# ------------------------------------------------------- 1. recipe references
REFERENCE_ID = re.compile(r"^[a-z0-9_.-]+:[a-z0-9/._-]+$")


def check_recipe_refs():
    checked = 0
    for path in our_files("recipe"):
        data = load_json(path)
        if data is None:
            continue

        def visit(key, value):
            nonlocal checked
            for ref in strings(value):
                if key in ITEM_KEYS and REFERENCE_ID.match(ref):
                    checked += 1
                    if not resolve_item(ref):
                        fail(f"UNRESOLVED_ITEM_REF {path.relative_to(ROOT)} {key}={ref}")
                if key in TRIM_PATTERN_KEYS and REFERENCE_ID.match(ref):
                    checked += 1
                    if not resolve_trim_pattern(ref):
                        fail(f"UNRESOLVED_TRIM_PATTERN {path.relative_to(ROOT)} {ref}")
        walk(data, visit)
    return checked


# ------------------------------------------------------ 2. models and textures
def check_models():
    checked = 0
    for base in (GENERATED, RESOURCES):
        root = base / "assets/vanillaplus/models"
        if not root.is_dir():
            continue
        for path in root.rglob("*.json"):
            data = load_json(path)
            if not data:
                continue
            parent = data.get("parent")
            if isinstance(parent, str) and ":" in parent:
                checked += 1
                namespace, _, parent_path = parent.partition(":")
                in_vanilla = f"assets/{namespace}/models/{parent_path}.json" in VANILLA.models
                in_local = (base / "assets" / namespace / "models" / f"{parent_path}.json").is_file()
                if not (in_vanilla or in_local):
                    fail(f"UNRESOLVED_MODEL_PARENT {path.relative_to(ROOT)} {parent}")
            layered = any(role.startswith("layer") for role in (data.get("textures") or {}))
            for role, texture in (data.get("textures") or {}).items():
                if not isinstance(texture, str):
                    continue
                checked += 1
                namespace, _, path_part = texture.partition(":")
                if layered and not path_part.startswith("item/"):
                    fail(f"ATLAS_MISMATCH {path.relative_to(ROOT)} {role}={texture}: an "
                         "item/generated model cannot mix block-atlas textures, it will not bake")
                relative = f"assets/{namespace or 'minecraft'}/textures/{path_part}.png"
                if VANILLA.available and relative in VANILLA.textures:
                    continue
                if any((source_root / "assets" / namespace / "textures" / f"{path_part}.png").is_file()
                       for source_root in (GENERATED, RESOURCES)):
                    continue
                fail(f"UNRESOLVED_TEXTURE {path.relative_to(ROOT)} {role}={texture}")
    return checked


# ----------------------------------------------------- 3. items -> model -> lang
def registered_items():
    source = ROOT / "src/main/java/com/vanillaplus/item/ModItemKeys.java"
    text = source.read_text(encoding="utf-8")
    items = re.findall(r'create\("([a-z0-9_]+)"\)', text)
    if not items:
        # A zero parse means the factory pattern drifted; the coverage loop
        # below would then pass on nothing without ever looking at a file.
        fail(f"REGISTRY_PATTERN_DRIFT ModItemKeys.java: the create(\"...\") pattern parsed 0 items")
    return items


def check_item_coverage(items):
    en = load_json(GENERATED / "assets/vanillaplus/lang/en_us.json") or {}
    zh = load_json(GENERATED / "assets/vanillaplus/lang/zh_cn.json") or {}
    signatures = {}
    for name in items:
        definition = GENERATED / "assets/vanillaplus/items" / f"{name}.json"
        model = GENERATED / "assets/vanillaplus/models/item" / f"{name}.json"
        if load_json(definition) is None:
            fail(f"NO_ITEM_DEFINITION {name}")
        data = load_json(model)
        if data is None:
            fail(f"NO_MODEL {name}")
        else:
            signature = json.dumps([data.get("parent"), sorted((data.get("textures") or {}).items())])
            signatures.setdefault(signature, []).append(name)
        if f"item.vanillaplus.{name}" not in en:
            fail(f"NO_EN_LANG {name}")
        if f"item.vanillaplus.{name}" not in zh:
            fail(f"NO_ZH_LANG {name}")
    for signature, names in signatures.items():
        if len(names) > 1:
            fail(f"DUPLICATE_MODEL {names} share an appearance, blueprint 5.5 wants them distinguishable")


# --------------------------------------------- 4. effects and potions resources
def registered_names(source, pattern):
    text = (ROOT / "src/main/java" / source).read_text(encoding="utf-8")
    names = re.findall(rf'{pattern}\("([a-z0-9_]+)"\)', text)
    if not names:
        # Same drift guard as registered_items: an empty parse would silently
        # skip every effect/potion key and icon check.
        fail(f"REGISTRY_PATTERN_DRIFT {source}: the {pattern}(\"...\") pattern parsed 0 names")
    return names


def check_effect_and_potion_coverage():
    """Vanilla names a potion stack as ``<item id>.effect.<potion name>``.

    A missing key shows the raw key in the slot, and a registered effect without
    a texture shows the missing-sprite tile in the buff corner, so neither bug is
    visible to a compiler or a model reference check.
    """
    en = load_json(GENERATED / "assets/vanillaplus/lang/en_us.json") or {}
    zh = load_json(GENERATED / "assets/vanillaplus/lang/zh_cn.json") or {}
    checked = 0

    for name in registered_names("com/vanillaplus/effect/ModEffectIds.java", "create"):
        for lang, table in (("en_us", en), ("zh_cn", zh)):
            checked += 1
            if f"effect.vanillaplus.{name}" not in table:
                fail(f"NO_EFFECT_LANG {name} missing from {lang}")
        checked += 1
        if not (RESOURCES / "assets/vanillaplus/textures/mob_effect" / f"{name}.png").is_file():
            fail(f"NO_EFFECT_ICON {name}: the HUD looks up vanillaplus:mob_effect/{name}")

    for name in registered_names("com/vanillaplus/potion/ModPotions.java", "ModPotionIds.create"):
        for lang, table in (("en_us", en), ("zh_cn", zh)):
            for prefix in ("item.minecraft.potion.effect.{}",
                           "item.minecraft.splash_potion.effect.{}",
                           "item.minecraft.lingering_potion.effect.{}",
                           "item.minecraft.tipped_arrow.effect.{}"):
                key = prefix.format(name)
                checked += 1
                if key not in table:
                    fail(f"NO_POTION_LANG {name} missing {key} from {lang}")
    return checked


# ------------------------------------------------------------- 5. advancements
CODE_AWARDED = {"conversion/observed"}


def check_advancements():
    awarded_ids = set()
    java_root = ROOT / "src/main/java"
    for path in java_root.rglob("*.java"):
        text = path.read_text(encoding="utf-8")
        if "ADVANCEMENT" in text or "getAdvancement" in text or "Advancement" in text:
            awarded_ids |= set(re.findall(r'id\("([a-z0-9_/]+)"\)', text))
    files = 0
    for path in our_files("advancement"):
        if "minecraft" in path.parts:
            continue
        data = load_json(path)
        if not data:
            continue
        files += 1
        criteria = data.get("criteria") or {}
        if not criteria:
            fail(f"NO_CRITERION {path.relative_to(ROOT)}")
            continue
        triggers = {value.get("trigger") or value.get("condition")
                    for value in criteria.values() if isinstance(value, dict)}
        if triggers == {"minecraft:impossible"}:
            key = path.as_posix().split("/advancement/")[-1][:-len(".json")]
            if key not in CODE_AWARDED:
                fail(f"DEAD_ADVANCEMENT {path.relative_to(ROOT)} only has an impossible criterion")
            elif key not in awarded_ids:
                fail(f"UNAWARDED_ADVANCEMENT {key} is impossible and no code awards it")
    return files


# ------------------------------------------------------------------ 6. mixins
def check_mixins():
    declared = 0
    mixin_classes = set()
    accessor_classes = set()
    for spec, package_root in (
            (RESOURCES / "vanillaplus.mixins.json", ROOT / "src/main/java"),
            (CLIENT / "resources/vanillaplus.client.mixins.json", ROOT / "src/client/java")):
        data = load_json(spec)
        if data is None:
            continue
        package = data.get("package", "")
        package_path = package.replace(".", "/")
        entries = list(data.get("mixins") or []) + list(data.get("client") or [])
        for entry in entries:
            declared += 1
            java = (package_root / package_path / f"{entry.split('.')[-1]}.java")
            if not java.is_file():
                fail(f"MISSING_MIXIN {spec.name} declares {entry}, no source file")
            else:
                # Accessor interfaces may be referenced by game code (mixin
                # generates their impl); plain mixin classes may never be.
                text = java.read_text(encoding="utf-8", errors="ignore")
                if "@Accessor" in text or "@Invoker" in text:
                    accessor_classes.add(entry.split(".")[-1])
                else:
                    mixin_classes.add(entry.split(".")[-1])
        existing = {}
        source_dir = package_root / package_path
        if source_dir.is_dir():
            existing = {p.stem for p in source_dir.rglob("*.java")}
            for name in sorted(existing - {e.split(".")[-1] for e in entries}):
                fail(f"UNDECLARED_MIXIN {source_dir.name}/{name}.java is not listed in {spec.name}")

    # A plain @Mixin class must never be loaded by game code: mixin classes
    # live outside the normal classloader and referencing them crashes at
    # runtime with "Illegal classload request" (round-14 field report: the
    # silverfish tick crashed the server exactly this way).
    for base in (ROOT / "src/main/java", ROOT / "src/client/java"):
        for path in base.rglob("*.java"):
            if path.parent.name == "mixin":
                continue
            text = path.read_text(encoding="utf-8", errors="ignore")
            for name in mixin_classes:
                if re.search(rf"\bcom\.vanillaplus\.mixin\.{name}\b", text):
                    fail(f"ILLEGAL_MIXIN_REFERENCE {path.relative_to(ROOT)} references "
                         f"mixin class {name}; only @Accessor/@Invoker interfaces may "
                         f"be referenced from game code")
    return declared


# --------------------------------------------------------------------- 7. jar
def check_jar():
    libs = ROOT / "build/libs"
    # Publication also drops classifier artifacts (-sources/-javadoc) here;
    # only the classifier-free jar is the one that actually ships.
    jars = [j for j in sorted(libs.glob("vanillaplus-*.jar"))
            if not j.stem.endswith(("-sources", "-javadoc"))]
    if not jars:
        fail("JAR_NOT_BUILT build/libs has no classifier-free vanillaplus-*.jar, the jar gate cannot run")
        return None
    if len(jars) > 1:
        fail(f"JAR_AMBIGUOUS build/libs holds {[j.name for j in jars]}, cannot pick the shipped one")
        return None
    with zipfile.ZipFile(jars[0]) as archive:
        names = set(archive.namelist())
        for required in ("fabric.mod.json", "data/vanillaplus/recipe/", "assets/vanillaplus/items/"):
            if not any(n.startswith(required) or n == required for n in names):
                fail(f"JAR_MISSING_ENTRY {required}")
        for name in names:
            if ".cache" in name:
                fail(f"JAR_CACHE {name}")
            if name.endswith(".java"):
                fail(f"JAR_SOURCE_LEAK {name}")
        for base in (GENERATED, RESOURCES):
            for path in base.rglob("*"):
                if not path.is_file() or ".cache" in path.as_posix():
                    continue
                relative = path.relative_to(base).as_posix()
                if relative.startswith(("developer", "LICENSE")):
                    continue
                if relative not in names:
                    fail(f"JAR_MISSING_RESOURCE {relative}")
    return len(names)


def main():
    refs = check_recipe_refs()
    models = check_models()
    items = registered_items()
    check_item_coverage(items)
    coverage = check_effect_and_potion_coverage()
    advancements = check_advancements()
    mixins = check_mixins()
    entries = check_jar()

    print(f"vanilla pack index: {'available' if VANILLA.available else 'UNAVAILABLE'}")
    print(f"recipe/model references checked: {refs + models}")
    print(f"registered items: {len(items)}")
    print(f"effect/potion keys and icons: {coverage}")
    print(f"advancements: {advancements}")
    print(f"mixins declared: {mixins}")
    print(f"jar entries: {entries if entries else 'n/a'}")
    for note in notes:
        print(f"NOTE {note}")
    if errors:
        print("\n".join(errors))
        print(f"RESOURCE_VERIFY_FAILED ({len(errors)} problem(s))")
        sys.exit(1)
    print("RESOURCE_VERIFY_OK")


main()
