"""Builds a Bedrock resource pack and Geyser mappings from the Java pack Polymer serves, so Bedrock players see our textures.

    python tools/bedrock_pack.py [--pack resource_pack.zip] [--geyser plugins/Geyser] [--items items.tsv] [--build build-copies]

Writes packs/CivilCraft.mcpack, custom_mappings/civilcraft.json (items, format 2) and custom_mappings/civilcraft_blocks.json
(blocks, format 1) under the Geyser folder. Geyser keys an item mapping by the vanilla item the server sends, and only the
running mod knows which one that is, so the tool loads every custom item in a Fabric class loader from the last build
(classes and test classes) and asks it. Pass --items to reuse a table written by an earlier run.

Icons: a flat model is its layers stacked with their tints. A model made of elements is rendered the way the inventory
shows it, with preview.py. Custom blocks are the note block states Polymer hands out, each a cube with one texture.
Worn armour gets a Bedrock attachable with the set's worn texture. Rerun after the Java pack changes: the pack version
follows its content, so Bedrock clients fetch the new one.
"""

import argparse
import glob
import hashlib
import io
import json
import os
import re
import subprocess
import sys
import tempfile
import uuid
import zipfile

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import preview  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
NS = 'civilcraft'
ICON = 64
PIECES = {'HELMET': ('helmet', 'humanoid', 'v.helmet_layer_visible = 0.0;'),
          'CHESTPLATE': ('chestplate', 'humanoid', 'v.chest_layer_visible = 0.0;'),
          'LEGGINGS': ('leggings', 'humanoid_leggings', 'v.leg_layer_visible = 0.0;'),
          'BOOTS': ('boots', 'humanoid', 'v.boot_layer_visible = 0.0;')}
HANDHELD = {'SWORD', 'PICKAXE', 'HOE', 'SHOVEL', 'AXE', 'STAFF', 'BOW', 'FISHING_ROD', 'TOOL_AXE', 'DAGGER', 'SPEAR', 'MACE'}
GEAR = HANDHELD | set(PIECES)

DUMP = r'''
import com.civilcraft.items.CustomItem;
import com.civilcraft.items.CustomItems;
import com.civilcraft.items.TestItems;
import com.civilcraft.items.content.ItemContent;
import net.minecraft.core.registries.BuiltInRegistries;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

public class Dump {
	public static void run(String path) throws Exception {
		TestItems.bootstrap();
		TestItems.reset();
		ItemContent.registerAll();
		try (PrintWriter out = new PrintWriter(path, StandardCharsets.UTF_8)) {
			for (CustomItem def : CustomItems.all()) {
				var look = def.look();
				String worn = look.armor() == null ? "" : look.wornAsset().toString();
				out.println(def.id() + "\t" + BuiltInRegistries.ITEM.getKey(look.base()) + "\t" + look.needsModelDefinition() + "\t" + def.kind()
					+ "\t" + def.stackSize() + "\t" + look.base().getDefaultMaxStackSize() + "\t" + worn + "\t" + look.armorColor()
					+ "\t" + def.name().replace('\t', ' '));
			}
		}
	}
}
'''

LAUNCH = r'''
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;

public class Launch {
	public static void main(String[] args) throws Exception {
		System.setProperty("fabric.development", "true");
		ClassLoader loader = new Knot(EnvType.CLIENT).init(new String[0]);
		Thread.currentThread().setContextClassLoader(loader);
		Class.forName("Dump", true, loader).getMethod("run", String.class).invoke(null, args[0]);
		System.exit(0);
	}
}
'''


def main_root():
    """The checkout that holds run/: this one, or the one a worktree under .claude/worktrees belongs to."""
    path = ROOT
    while path != os.path.dirname(path):
        if os.path.isdir(os.path.join(path, 'run', 'bedrock-proxy')):
            return path
        path = os.path.dirname(path)
    return ROOT


def find_jdk():
    for home in [os.environ.get('JAVA_HOME', '')] + sorted(glob.glob('C:/Program Files/Java/jdk-2[5-9]*')):
        if home and os.path.exists(os.path.join(home, 'bin', 'javac.exe' if os.name == 'nt' else 'javac')):
            return os.path.join(home, 'bin')
    raise SystemExit('No JDK 25 or newer found. Set JAVA_HOME or pass --items.')


def dump_items(build):
    """Every custom item with its base item, asked of the mod itself in a Fabric class loader. Starts no game or server."""
    argfiles = glob.glob(os.path.join(build, 'loom-cache', 'argFiles', '*'))
    if not argfiles:
        raise SystemExit('No Loom arg file under ' + build + '. Build once (with tests) or pass --items.')
    lines = open(argfiles[0], encoding='utf-8').read().split('\n')
    classpath = [p for p in lines[lines.index('-classpath') + 1].replace('"', '').split(';') if 'gametest' not in p]
    own = [os.path.join(build, *p) for p in (('classes', 'java', 'main'), ('resources', 'main'), ('classes', 'java', 'test'), ('resources', 'test'))]
    classpath = own + [p for p in classpath if p not in own]
    jdk = find_jdk()
    with tempfile.TemporaryDirectory() as tmp:
        for name, source in (('Dump', DUMP), ('Launch', LAUNCH)):
            with open(os.path.join(tmp, name + '.java'), 'w', encoding='utf-8') as f:
                f.write(source)
        out = os.path.join(tmp, 'classes')
        cp = os.pathsep.join(classpath)
        subprocess.run([os.path.join(jdk, 'javac'), '-cp', cp, '-d', out, os.path.join(tmp, 'Dump.java'), os.path.join(tmp, 'Launch.java')], check=True)
        table = os.path.join(tmp, 'items.tsv')
        run = subprocess.run([os.path.join(jdk, 'java'), '-Xmx3g', '-cp', out + os.pathsep + cp, 'Launch', table], capture_output=True, text=True)
        if run.returncode != 0 or not os.path.exists(table):
            sys.stderr.write(run.stdout[-3000:] + run.stderr[-3000:])
            raise SystemExit('The item dump failed')
        return open(table, encoding='utf-8').read()


def parse_items(text):
    items = {}
    for line in text.splitlines():
        if not line.strip():
            continue
        cols = line.split('\t')
        worn = re.search(r'/ ([a-z0-9_.-]+:[a-z0-9_/.-]+)\]', cols[6])
        items[cols[0]] = {'base': cols[1], 'kind': cols[3], 'stack': int(cols[4]), 'base_stack': int(cols[5]),
                          'worn': worn.group(1) if worn else None, 'dye': int(cols[7]), 'name': re.sub(r'[&\u00a7][0-9a-fk-or]', '', cols[8]).strip()}
    return items


class Assets:
    """Reads the Polymer pack first and the client jar second, so vanilla parents and textures resolve too."""

    def __init__(self, pack, jar):
        self.pack = zipfile.ZipFile(pack)
        self.jar = zipfile.ZipFile(jar)
        self.names = set(self.pack.namelist())
        self.cache = {}

    def read(self, path):
        if path in self.names:
            return self.pack.read(path)
        try:
            return self.jar.read(path)
        except KeyError:
            return None

    def json(self, path):
        data = self.read(path)
        return None if data is None else json.loads(data)

    def image(self, ref, folder='textures'):
        """A texture as RGBA, the first frame of an animated strip."""
        space, _, path = ref.rpartition(':')
        data = self.read('assets/%s/%s/%s.png' % (space or 'minecraft', folder, path))
        if data is None:
            return None
        image = Image.open(io.BytesIO(data)).convert('RGBA')
        width, height = image.size
        return image.crop((0, 0, width, width)) if height > width and height % width == 0 else image

    def get(self, ref):
        """The texture as a float array, for preview.py."""
        if ref not in self.cache:
            image = self.image(ref)
            if image is None:
                image = Image.new('RGBA', (16, 16), (255, 0, 255, 255))
            self.cache[ref] = np.asarray(image, dtype=np.float32)
        return self.cache[ref]

    def model(self, ref):
        """A model with its parents folded in: textures merged, the nearest elements and gui display, and whether it is flat."""
        merged = {'textures': {}, 'elements': None, 'gui': None, 'flat': False}
        seen = 0
        while ref and seen < 16:
            seen += 1
            space, _, path = ref.rpartition(':')
            if path in ('builtin/generated', 'item/generated') and (space or 'minecraft') == 'minecraft':
                merged['flat'] = merged['elements'] is None
                break
            data = self.json('assets/%s/models/%s.json' % (space or 'minecraft', path))
            if data is None:
                return None
            for key, value in data.get('textures', {}).items():
                merged['textures'].setdefault(key, value)
            if merged['elements'] is None and 'elements' in data:
                merged['elements'] = data['elements']
            if merged['gui'] is None and 'gui' in data.get('display', {}):
                merged['gui'] = data['display']['gui']
            ref = data.get('parent')
        return merged


def static_model(node):
    """The model the inventory shows: the fallback or false branch of every switch."""
    while isinstance(node, dict):
        kind = node.get('type', '').replace('minecraft:', '')
        if kind == 'model':
            return node
        node = node.get('fallback') or node.get('on_false') or (node.get('cases') or [{}])[0].get('model') or (node.get('entries') or [{}])[0].get('model')
    return None


def tint_colour(tint):
    if not tint:
        return None
    value = tint.get('value', tint.get('default'))
    if isinstance(value, list):
        return tuple(int(c * 255) for c in value[:3])
    return None if value is None else ((value >> 16) & 255, (value >> 8) & 255, value & 255)


def multiply(image, colour):
    if colour is None:
        return image
    data = np.asarray(image, dtype=np.float32).copy()
    data[..., :3] *= np.array(colour, dtype=np.float32) / 255.0
    return Image.fromarray(np.clip(data, 0, 255).astype(np.uint8), 'RGBA')


def default_uv(element, face):
    """The UV the game gives a face that names none: the element's own outline on that side."""
    (x1, y1, z1), (x2, y2, z2) = element['from'], element['to']
    return {'down': [x1, 16 - z2, x2, 16 - z1], 'up': [x1, z1, x2, z2], 'north': [16 - x2, 16 - y2, 16 - x1, 16 - y1],
            'south': [x1, 16 - y2, x2, 16 - y1], 'west': [z1, 16 - y2, z2, 16 - y1], 'east': [16 - z2, 16 - y2, 16 - z1, 16 - y1]}[face]


def resolve(texture, ref):
    while ref and ref.startswith('#'):
        ref = texture.get(ref[1:])
    return ref


def icon(assets, node):
    """The inventory icon of an item model definition, or None with the reason."""
    leaf = static_model(node)
    if leaf is None:
        return None, 'no plain model in the definition'
    model = assets.model(leaf['model'])
    if model is None:
        return None, 'missing model ' + leaf['model']
    tints = leaf.get('tints', [])
    textures = model['textures']
    if model['flat']:
        layers = []
        for i in range(8):
            ref = resolve(textures, textures.get('layer%d' % i))
            if ref is None:
                continue
            image = assets.image(ref)
            if image is None:
                return None, 'missing texture ' + ref
            layers.append(multiply(image, tint_colour(tints[i]) if i < len(tints) else None))
        if not layers:
            return None, 'flat model without layers'
        size = max(layer.size[0] for layer in layers)
        out = Image.new('RGBA', (size, size))
        for layer in layers:
            out.alpha_composite(layer.resize((size, size), Image.NEAREST))
        return out, None
    if model['elements']:
        quads = []
        for element in model['elements']:
            for name, face in element.get('faces', {}).items():
                ref = resolve(textures, face['texture'])
                if ref is None:
                    continue
                colour = tint_colour(tints[face['tintindex']]) if face.get('tintindex', -1) >= 0 and face['tintindex'] < len(tints) else None
                key = ref if colour is None else '%s@%02x%02x%02x' % ((ref,) + colour)
                if key not in assets.cache:
                    assets.cache[key] = np.asarray(multiply(Image.fromarray(assets.get(ref).astype(np.uint8), 'RGBA'), colour), dtype=np.float32)
                one = dict(element, faces={name: dict(face, texture='#k', uv=face.get('uv') or default_uv(element, name))})
                quads.extend(preview.element_quads(one, lambda _, key=key: assets.cache[key]))
        if not quads:
            return None, 'model without faces'
        gui = model['gui'] or {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625] * 3}
        scale = gui.get('scale', [1, 1, 1])[0]
        move = gui.get('translation', [0, 0, 0])
        return preview.render(quads, preview.display_matrix(gui.get('rotation', [0, 0, 0])), size=ICON, scale=ICON / 16 * scale,
                              shift=(move[0] * ICON / 16, move[1] * ICON / 16)), None
    particle = resolve(textures, textures.get('particle'))
    image = assets.image(particle) if particle else None
    return (image, None) if image else (None, 'no elements, layers or particle')


def worn_texture(assets, asset, layer, dye):
    """The worn sheet of an equipment asset for one layer, dyed layers in the item's colour."""
    space, _, path = asset.rpartition(':')
    data = assets.json('assets/%s/equipment/%s.json' % (space, path))
    if not data or layer not in data.get('layers', {}):
        return None
    out = None
    for entry in data['layers'][layer]:
        tspace, _, tpath = entry['texture'].rpartition(':')
        image = assets.image('%s:entity/equipment/%s/%s' % (tspace or 'minecraft', layer, tpath))
        if image is None:
            return None
        if 'dyeable' in entry:
            colour = dye if dye >= 0 else entry['dyeable'].get('color_when_undyed', 0xFFFFFF)
            image = multiply(image, ((colour >> 16) & 255, (colour >> 8) & 255, colour & 255))
        if out is None:
            out = Image.new('RGBA', image.size)
        out.alpha_composite(image.resize(out.size, Image.NEAREST))
    return out


def png(image):
    buffer = io.BytesIO()
    image.save(buffer, 'PNG', optimize=True)
    return buffer.getvalue()


def dumps(data):
    return json.dumps(data, indent=2, ensure_ascii=False).encode('utf-8')


def build(args):
    root = main_root()
    pack_path = args.pack or os.path.join(root, 'run', 'server', 'polymer', 'resource_pack.zip')
    geyser = args.geyser or os.path.join(root, 'run', 'bedrock-proxy', 'plugins', 'Geyser')
    if args.items:
        table = open(args.items, encoding='utf-8').read()
    else:
        build_dir = args.build or next(p for p in (os.path.join(ROOT, 'build-copies'), os.path.join(ROOT, 'build')) if os.path.isdir(p))
        table = dump_items(build_dir)
        if args.save_items:
            with open(args.save_items, 'w', encoding='utf-8') as f:
                f.write(table)
    items = parse_items(table)
    assets = Assets(pack_path, args.jar or preview.find_jar())
    files = {}
    item_textures, mappings, problems, skipped = {}, {}, [], []
    prefix = 'assets/%s/items/' % NS

    for entry in sorted(n for n in assets.names if n.startswith(prefix) and n.endswith('.json')):
        name = entry[len(prefix):-5]
        folder = name.split('/')[0] if '/' in name else ''
        if folder in ('mob', 'fx'):
            skipped.append(name)
            continue
        info = items.get(name)
        if folder == 'gui':
            info = {'base': 'minecraft:paper', 'kind': 'GUI', 'stack': 64, 'base_stack': 64, 'worn': None, 'dye': -1,
                    'name': name[4:].replace('_', ' ').capitalize()}
        if info is None:
            problems.append(name + ': not a registered item, so its base item is unknown')
            continue
        image, why = icon(assets, json.loads(assets.read(entry))['model'])
        if image is None:
            problems.append(name + ': ' + why)
            continue
        flat_name = name.replace('/', '_')
        bedrock_id = '%s:%s' % (NS, flat_name)
        shorthand = '%s.%s' % (NS, flat_name)
        texture = 'textures/items/%s/%s' % (NS, flat_name)
        files[texture + '.png'] = png(image)
        item_textures[shorthand] = {'textures': texture}
        options = {'icon': shorthand}
        if info['kind'] != 'GUI':
            options['creative_category'] = 'equipment' if info['kind'] in GEAR else 'items'
        if info['kind'] in HANDHELD:
            options['display_handheld'] = True
        definition = {'type': 'definition', 'model': '%s:%s' % (NS, name), 'bedrock_identifier': bedrock_id,
                      'display_name': info['name'], 'bedrock_options': options}
        if info['stack'] != info['base_stack'] and not (info['base_stack'] == 1 and info['stack'] > 1):
            definition['components'] = {'minecraft:max_stack_size': info['stack']}
        mappings.setdefault(info['base'], []).append(definition)

        piece = PIECES.get(info['kind'])
        if piece and info['worn'] and info['base'].endswith('_' + piece[0]):
            sheet = worn_texture(assets, info['worn'], piece[1], info['dye'])
            if sheet is None:
                problems.append(name + ': no worn texture for ' + info['worn'])
                continue
            data = png(sheet)
            worn_path = 'textures/models/armor/%s/%s_%s' % (NS, info['worn'].replace(':', '_').replace('/', '_'), hashlib.sha1(data).hexdigest()[:8])
            files[worn_path + '.png'] = data
            files['attachables/%s/%s.json' % (NS, flat_name)] = dumps({
                'format_version': '1.21.50',
                'minecraft:attachable': {'description': {
                    'identifier': bedrock_id,
                    'materials': {'default': 'armor', 'enchanted': 'armor_enchanted'},
                    'textures': {'default': worn_path, 'enchanted': 'textures/misc/enchanted_actor_glint'},
                    'geometry': {'default': 'geometry.player.armor.' + piece[0]},
                    'scripts': {'parent_setup': piece[2]},
                    'render_controllers': ['controller.render.armor']}}})

    # Custom blocks: the note block states Polymer gave a model of ours.
    terrain, overrides = {}, {}
    variants = (assets.json('assets/minecraft/blockstates/note_block.json') or {}).get('variants', {})
    for state, variant in sorted(variants.items()):
        variant = variant[0] if isinstance(variant, list) else variant
        if not variant['model'].startswith(NS + ':'):
            continue
        if variant.get('x', 0) or variant.get('y', 0):
            problems.append('note_block[%s]: turned models are not mapped' % state)
            continue
        model = assets.model(variant['model'])
        faces = {}
        for element in (model or {}).get('elements') or []:
            if element['from'] == [0, 0, 0] and element['to'] == [16, 16, 16]:
                faces = {face: resolve(model['textures'], data['texture']) for face, data in element['faces'].items()}
                break
        if not faces:
            problems.append('note_block[%s]: %s is not a full cube' % (state, variant['model']))
            continue
        instances = {}
        for face, ref in faces.items():
            short = '%s_%s' % (NS, ref.rpartition(':')[2].replace('/', '_').replace('block_', '', 1))
            if short not in terrain:
                image = assets.image(ref)
                if image is None:
                    problems.append('note_block[%s]: missing texture %s' % (state, ref))
                    break
                path = 'textures/blocks/%s/%s' % (NS, short[len(NS) + 1:])
                files[path + '.png'] = png(image)
                alpha = np.asarray(image)[..., 3]
                terrain[short] = {'textures': path, 'render': 'opaque' if alpha.min() == 255 else 'alpha_test' if set(np.unique(alpha)) <= {0, 255} else 'blend'}
            instances[face] = {'texture': short, 'render_method': terrain[short]['render'], 'face_dimming': True, 'ambient_occlusion': True}
        else:
            if len({json.dumps(v, sort_keys=True) for v in instances.values()}) == 1:
                instances = {'*': next(iter(instances.values()))}
            key = ','.join(sorted(state.split(',')))
            overrides[key] = {'material_instances': instances}

    blocks = None
    if overrides:
        first = next(iter(overrides.values()))
        blocks = {'format_version': 1, 'blocks': {'minecraft:note_block': {
            'name': NS + '_block', 'display_name': 'CivilCraft block', 'included_in_creative_inventory': False,
            'only_override_states': True, 'material_instances': first['material_instances'], 'state_overrides': overrides}}}

    files['textures/item_texture.json'] = dumps({'resource_pack_name': NS, 'texture_name': 'atlas.items', 'texture_data': item_textures})
    if terrain:
        files['textures/terrain_texture.json'] = dumps({'resource_pack_name': NS, 'texture_name': 'atlas.terrain', 'padding': 8, 'num_mip_levels': 4,
                                                        'texture_data': {k: {'textures': v['textures']} for k, v in terrain.items()}})
    icon_png = assets.read('pack.png')
    files['pack_icon.png'] = png(Image.open(io.BytesIO(icon_png)).convert('RGBA').resize((128, 128), Image.LANCZOS)) if icon_png else png(Image.new('RGBA', (16, 16), (40, 40, 48, 255)))

    digest = hashlib.sha1()
    for path in sorted(files):
        digest.update(path.encode('utf-8'))
        digest.update(files[path])
    h = digest.hexdigest()
    version = [1, int(h[:4], 16), int(h[4:8], 16)]
    files['manifest.json'] = dumps({
        'format_version': 2,
        'header': {'name': 'CivilCraft', 'description': 'CivilCraft Reimagined textures for Bedrock', 'uuid': str(uuid.uuid5(uuid.NAMESPACE_URL, 'civilcraft:bedrock-pack')),
                   'version': version, 'min_engine_version': [1, 21, 0]},
        'modules': [{'type': 'resources', 'uuid': str(uuid.uuid5(uuid.NAMESPACE_URL, 'civilcraft:bedrock-pack/resources')), 'version': version}]})

    validate(files, mappings, blocks)

    os.makedirs(os.path.join(geyser, 'packs'), exist_ok=True)
    os.makedirs(os.path.join(geyser, 'custom_mappings'), exist_ok=True)
    with zipfile.ZipFile(os.path.join(geyser, 'packs', 'CivilCraft.mcpack'), 'w', zipfile.ZIP_DEFLATED) as out:
        for path in sorted(files):
            info = zipfile.ZipInfo(path, (1980, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_DEFLATED
            out.writestr(info, files[path])
    with open(os.path.join(geyser, 'custom_mappings', 'civilcraft.json'), 'wb') as f:
        f.write(dumps({'format_version': 2, 'items': dict(sorted(mappings.items()))}))
    blocks_path = os.path.join(geyser, 'custom_mappings', 'civilcraft_blocks.json')
    if blocks:
        with open(blocks_path, 'wb') as f:
            f.write(dumps(blocks))
    elif os.path.exists(blocks_path):
        os.remove(blocks_path)

    count = sum(len(v) for v in mappings.values())
    attachables = sum(1 for p in files if p.startswith('attachables/'))
    print('items mapped: %d on %d base items, attachables: %d, block states: %d, block textures: %d, pack version %s'
          % (count, len(mappings), attachables, len(overrides), len(terrain), '.'.join(map(str, version))))
    print('skipped %d mob and fx models (display entities Geyser does not draw)' % len(skipped))
    for line in problems:
        print('  no mapping: ' + line)


def validate(files, mappings, blocks):
    """Every path and shorthand the JSON points at exists in the pack, and every Bedrock id is used once."""
    errors = []
    for path, data in files.items():
        if path.endswith('.json'):
            json.loads(data)
    shorthands = json.loads(files['textures/item_texture.json'])['texture_data']
    for short, entry in shorthands.items():
        if entry['textures'] + '.png' not in files:
            errors.append('item texture missing: ' + entry['textures'])
    ids = set()
    for base, definitions in mappings.items():
        for definition in definitions:
            if definition['bedrock_identifier'] in ids:
                errors.append('duplicate Bedrock id ' + definition['bedrock_identifier'])
            ids.add(definition['bedrock_identifier'])
            if definition['bedrock_options']['icon'] not in shorthands:
                errors.append('icon without a texture: ' + definition['bedrock_options']['icon'])
    for path, data in files.items():
        if path.startswith('attachables/'):
            description = json.loads(data)['minecraft:attachable']['description']
            if description['textures']['default'] + '.png' not in files:
                errors.append('attachable texture missing: ' + path)
            if description['identifier'] not in ids:
                errors.append('attachable for an unmapped item: ' + path)
    if blocks:
        terrain = json.loads(files['textures/terrain_texture.json'])['texture_data']
        for path in (entry['textures'] for entry in terrain.values()):
            if path + '.png' not in files:
                errors.append('block texture missing: ' + path)
        block = blocks['blocks']['minecraft:note_block']
        for override in [block] + list(block['state_overrides'].values()):
            for instance in override['material_instances'].values():
                if instance['texture'] not in terrain:
                    errors.append('block shorthand missing: ' + instance['texture'])
    manifest = json.loads(files['manifest.json'])
    if manifest['header']['uuid'] == manifest['modules'][0]['uuid'] or len(manifest['header']['version']) != 3:
        errors.append('bad manifest')
    if errors:
        raise SystemExit('Pack is invalid:\n  ' + '\n  '.join(errors[:50]))


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--pack', help='the Java pack Polymer built (default run/server/polymer/resource_pack.zip)')
    parser.add_argument('--geyser', help='the Geyser data folder (default run/bedrock-proxy/plugins/Geyser)')
    parser.add_argument('--items', help='an item table from --save-items, instead of asking the mod')
    parser.add_argument('--save-items', help='where to keep the item table the mod gave')
    parser.add_argument('--build', help='the Gradle build folder with classes, test classes and loom-cache')
    parser.add_argument('--jar', help='the Minecraft client jar (default: the Loom cache)')
    build(parser.parse_args())
