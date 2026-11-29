import { messageOf } from './errors';

const CACHE_NAME = 'flagon-pack';
const PARALLEL_FETCHES = 4;

export interface LooseFiles {
    want(hashes: string): void;
    take(hash: string): ArrayBuffer | null;
}

declare global {
    var __flagonResources: ArrayBuffer | undefined;
    var __flagonApart: LooseFiles | undefined;
}

export function packUrlOf(bundleUrl: string): string {
    return bundleUrl.replace(/\/(?:js|wasm|jspi)\/([^/]+)\.(?:js|wasm)$/, '/$1.pack');
}

// vite serves index.html for missing files
export function isServed(response: Response): boolean {
    const type = response.headers.get('content-type') ?? '';
    return response.ok && !type.includes('text/html');
}

async function openCache(): Promise<Cache | undefined> {
    if (typeof caches === 'undefined') {
        return undefined;
    }
    try {
        return await caches.open(CACHE_NAME);
    } catch {
        // none in insecure or private contexts
        return undefined;
    }
}

async function fetchRevalidated(url: string, cache: Cache | undefined): Promise<Response> {
    const cached = await cache?.match(url);
    const headers = new Headers();
    const etag = cached?.headers.get('etag');
    const lastModified = cached?.headers.get('last-modified');
    if (etag) {
        headers.set('if-none-match', etag);
    } else if (lastModified) {
        headers.set('if-modified-since', lastModified);
    }
    const response = await fetch(url, { headers, cache: 'no-store' });
    if (response.status === 304 && cached) {
        return cached;
    }
    const cacheable = response.headers.has('etag') || response.headers.has('last-modified');
    if (cache && cacheable && isServed(response)) {
        cache.put(url, response.clone()).catch(() => {});
    }
    return response;
}

class LooseFileStore implements LooseFiles {
    private readonly arrived = new Map<string, ArrayBuffer>();
    private readonly queue: string[] = [];

    constructor(
        private readonly base: string,
        private readonly cache: Cache | undefined,
    ) {}

    want(hashes: string): void {
        const wanted = hashes.split(',').filter((hash) => hash.length > 0);
        this.queue.push(...wanted);
        for (let i = 0; i < PARALLEL_FETCHES; i++) {
            void this.drain();
        }
        const keep = new Set(wanted);
        for (const hash of this.arrived.keys()) {
            if (!keep.has(hash)) {
                this.arrived.delete(hash);
            }
        }
        void this.evictExcept(keep);
    }

    take(hash: string): ArrayBuffer | null {
        const file = this.arrived.get(hash);
        if (file) {
            return file;
        }
        this.moveToFront(hash);
        return null;
    }

    async preloadCached(): Promise<void> {
        const cache = this.cache;
        if (!cache) {
            return;
        }
        const keys = (await cache.keys()).filter((key) => key.url.startsWith(this.base));
        await Promise.all(
            keys.map(async (key) => {
                const cached = await cache.match(key);
                if (cached) {
                    this.arrived.set(this.hashOf(key.url), await cached.arrayBuffer());
                }
            }),
        );
    }

    private hashOf(url: string): string {
        return url.slice(this.base.length);
    }

    private moveToFront(hash: string): void {
        const at = this.queue.indexOf(hash);
        if (at > 0) {
            this.queue.splice(at, 1);
            this.queue.unshift(hash);
        }
    }

    private async drain(): Promise<void> {
        for (let hash = this.queue.shift(); hash !== undefined; hash = this.queue.shift()) {
            // oxlint-disable-next-line no-await-in-loop -- one fetch per worker at a time
            await this.load(hash);
        }
    }

    private async load(hash: string): Promise<void> {
        if (this.arrived.has(hash)) {
            return;
        }
        const url = this.base + hash;
        try {
            const cached = await this.cache?.match(url);
            if (cached) {
                this.arrived.set(hash, await cached.arrayBuffer());
                return;
            }
            const response = await fetch(url);
            if (!isServed(response)) {
                console.warn(`flagon: ${url} answered ${response.status}`);
                return;
            }
            this.cache?.put(url, response.clone()).catch(() => {});
            this.arrived.set(hash, await response.arrayBuffer());
        } catch (failure) {
            console.warn(`flagon: could not fetch ${url}: ${messageOf(failure)}`);
        }
    }

    private async evictExcept(keep: Set<string>): Promise<void> {
        const cache = this.cache;
        if (!cache) {
            return;
        }
        try {
            const keys = await cache.keys();
            const stale = keys.filter(
                (key) => key.url.startsWith(this.base) && !keep.has(this.hashOf(key.url)),
            );
            await Promise.all(stale.map((key) => cache.delete(key)));
        } catch {
            // best effort
        }
    }
}

export async function loadPack(bundleUrl: string): Promise<void> {
    globalThis.__flagonResources = undefined;
    const url = packUrlOf(bundleUrl);
    try {
        const cache = await openCache();
        const loose = new LooseFileStore(
            new URL(url.replace(/\.pack$/, '.files/'), location.origin).href,
            cache,
        );
        globalThis.__flagonApart = loose;
        const preloaded = loose.preloadCached();
        const response = await fetchRevalidated(url, cache);
        if (isServed(response) && response.body) {
            const unzipped = response.body.pipeThrough(new DecompressionStream('gzip'));
            const pack = await new Response(unzipped).arrayBuffer();
            if (pack.byteLength > 0) {
                globalThis.__flagonResources = pack;
            }
        }
        await preloaded;
    } catch (failure) {
        console.warn(`flagon: could not load ${url}: ${messageOf(failure)}`);
    }
}
