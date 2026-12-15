// vercel refuses files over 100 mb, so this stores those as brotli
import { readdirSync, readFileSync, statSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { brotliCompressSync, constants } from 'node:zlib';

const LIMIT = 100_000_000;

const root = process.argv[2];
if (!root) {
    throw new Error('usage: compress-deploy.ts <directory>');
}

const headers = [];
for (const name of readdirSync(root, { recursive: true, encoding: 'utf8' })) {
    const file = join(root, name);
    const { size } = statSync(file);
    if (size < LIMIT) {
        continue;
    }
    const packed = brotliCompressSync(readFileSync(file), {
        params: {
            [constants.BROTLI_PARAM_QUALITY]: 9,
            [constants.BROTLI_PARAM_LGWIN]: constants.BROTLI_MAX_WINDOW_BITS,
            [constants.BROTLI_PARAM_SIZE_HINT]: size,
        },
    });
    if (packed.length >= LIMIT) {
        throw new Error(`${name} is ${packed.length} bytes as brotli, over the vercel limit`);
    }
    writeFileSync(file, packed);
    headers.push({
        source: `/${name}`,
        headers: [{ key: 'Content-Encoding', value: 'br' }],
    });
    console.log(`${name}: ${size} to ${packed.length} bytes`);
}

const config = join(root, 'vercel.json');
const site = JSON.parse(readFileSync(config, 'utf8'));
writeFileSync(config, JSON.stringify({ ...site, headers: [...(site.headers ?? []), ...headers] }));
