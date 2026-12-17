// downloads a minecraft version from mojang into vendor/<version>/
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';

interface Download {
    url: string;
    sha1: string;
    path?: string;
}

interface Library {
    name: string;
    natives?: unknown;
    rules?: unknown;
    downloads?: { artifact?: Download };
}

interface Version {
    downloads: { client: Download };
    libraries: Library[];
    assetIndex: Download & { id: string };
    javaVersion?: { majorVersion: number };
}

const VERSIONS = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const LIBRARIES = 'https://libraries.minecraft.net/';
const OBJECTS = 'https://resources.download.minecraft.net/';
const PARALLEL = 16;

// flagon brings lwjgl and input; realms needs tls sockets; netty patches jndi
const SKIPPED = [
    'org.lwjgl.',
    'org.lwjgl:',
    'net.java.jinput:',
    'net.java.jutils:',
    'com.mojang:realms:',
    'com.mojang:netty:',
    'org.apache.httpcomponents:',
    'commons-logging:',
];
// written only when the folder has none, so a checked-in list wins
const LISTS: Record<string, string> = {
    // log4j scans these for plugins
    'preserve.txt': 'org.apache.logging.log4j.core.pattern.*\n',
    // paulscode calls its sound libraries by name
    'reflect.txt': 'paulscode.sound.libraries.*\n',
    // load after start, except what the game reads first
    'apart.txt':
        'minecraft/lang/*.lang\nassets/minecraft/textures/gui/presets/*\n' +
        '!assets/minecraft/lang/en_us.json\n!assets/indexes/*.json\n' +
        '!minecraft/resourcepacks/*.zip\n!minecraft/font/*.zip\n!minecraft/sounds.json\n' +
        '!minecraft/textures/gui/title/background/*\n',
    // no java serialization
    'serial.txt': '',
};

const version = process.argv[2] ?? '1.8.9';
const program = resolve(import.meta.dir, '..', 'vendor', version);

const listed = (await json(VERSIONS)) as { versions: (Download & { id: string })[] };
const entry = listed.versions.find((candidate) => candidate.id === version);
if (!entry) {
    console.error(`mojang lists no version ${version}`);
    process.exit(1);
}
const manifest = JSON.parse(new TextDecoder().decode(await fetched(entry))) as Version;

const lists = { ...LISTS };
// the vulkan renderer reads feature structs by name
if (manifest.libraries.some((library) => library.name.startsWith('org.lwjgl:lwjgl-vulkan:'))) {
    lists['reflect.txt'] += 'org.lwjgl.vulkan.VkPhysicalDevice*Features*\n';
}
// netty 4.1 checks the method names it leaves out of leak traces, and 4.2 finds a fence by handle
if (manifest.libraries.some((library) => /^io\.netty:netty-common:4\.[1-9]/.test(library.name))) {
    lists['reflect.txt'] +=
        'io.netty.util.ReferenceCountUtil\nio.netty.buffer.AbstractByteBufAllocator\n' +
        'io.netty.buffer.AdvancedLeakAwareByteBuf\nio.netty.util.concurrent.ConcurrentSkipListIntObjMultimap*\n';
}
mkdirSync(join(program, 'deps'), { recursive: true });
for (const [name, globs] of Object.entries(lists)) {
    if (!existsSync(join(program, name))) {
        writeFileSync(join(program, name), globs);
    }
}
// java 17 versions outgrow teavm's precise analysis and its default heap
if (
    (manifest.javaVersion?.majorVersion ?? 8) >= 17 &&
    !existsSync(join(program, 'bundle.properties'))
) {
    writeFileSync(join(program, 'bundle.properties'), 'fastAnalysis=true\ncompilerMemory=8192\n');
}

const wanted = new Map<string, Download>();
wanted.set(`${version}.jar`, manifest.downloads.client);
for (const library of manifest.libraries) {
    if (library.natives || library.rules || SKIPPED.some((name) => library.name.startsWith(name))) {
        continue;
    }
    const artifact = library.downloads?.artifact;
    const path = artifact?.path ?? mavenPath(library.name);
    wanted.set(
        join('deps', path.split('/').pop()!),
        artifact ?? { url: LIBRARIES + path, sha1: '' },
    );
}
const indexPath = join('assets', 'indexes', `${manifest.assetIndex.id}.json`);
wanted.set(indexPath, manifest.assetIndex);

// jars of another version would join the classpath
for (const folder of ['.', 'deps']) {
    for (const name of readdirSync(join(program, folder))) {
        const path = join(folder, name);
        if (name.endsWith('.jar') && !wanted.has(path)) {
            rmSync(join(program, path));
        }
    }
}
await fetchAll(wanted);

// launcher layout; the game reads them via the index
const index = JSON.parse(readFileSync(join(program, indexPath), 'utf8')) as {
    objects: Record<string, { hash: string }>;
};
const objects = new Map<string, Download>();
for (const { hash } of Object.values(index.objects)) {
    const object = `${hash.slice(0, 2)}/${hash}`;
    objects.set(join('assets', 'objects', object), { url: OBJECTS + object, sha1: hash });
}
await fetchAll(objects);

// a browser tab has one thread: fewer chunks to generate and tick; a preset would override them
const options = join(program, 'defaults', 'options.txt');
const versionJson = Bun.spawnSync(['unzip', '-p', join(program, `${version}.jar`), 'version.json']);
if (versionJson.success && !existsSync(options)) {
    const { world_version: data } = JSON.parse(versionJson.stdout.toString()) as {
        world_version: number;
    };
    mkdirSync(dirname(options), { recursive: true });
    writeFileSync(
        options,
        `version:${data}\ngraphicsPreset:"custom"\nrenderDistance:8\nsimulationDistance:6\n`,
    );
}

console.log(
    `${version} downloaded to vendor/${version}/ with ${wanted.size - 2} libraries and ${objects.size} assets`,
);

async function fetchAll(files: Map<string, Download>): Promise<void> {
    const queue = [...files].filter(([path, download]) => !holds(path, download.sha1));
    const workers = Array.from({ length: PARALLEL }, async () => {
        for (let next = queue.shift(); next; next = queue.shift()) {
            const [path, download] = next;
            mkdirSync(dirname(join(program, path)), { recursive: true });
            // oxlint-disable-next-line no-await-in-loop -- one fetch per worker at a time
            writeFileSync(join(program, path), await fetched(download));
        }
    });
    await Promise.all(workers);
}

function holds(path: string, sha1: string): boolean {
    const file = join(program, path);
    return existsSync(file) && (!sha1 || sha1Of(readFileSync(file)) === sha1);
}

async function fetched(download: Download): Promise<Uint8Array> {
    const response = await fetch(download.url);
    if (!response.ok) {
        throw new Error(`${download.url}: ${response.status}`);
    }
    const bytes = new Uint8Array(await response.arrayBuffer());
    if (download.sha1 && sha1Of(bytes) !== download.sha1) {
        throw new Error(`${download.url}: sha1 differs from ${download.sha1}`);
    }
    return bytes;
}

async function json(url: string): Promise<unknown> {
    const response = await fetch(url);
    if (!response.ok) {
        throw new Error(`${url}: ${response.status}`);
    }
    return response.json();
}

function sha1Of(bytes: Uint8Array): string {
    return createHash('sha1').update(bytes).digest('hex');
}

function mavenPath(coordinate: string): string {
    const [group, artifact, release] = coordinate.split(':');
    return `${group.replaceAll('.', '/')}/${artifact}/${release}/${artifact}-${release}.jar`;
}
