import { messageOf } from './errors';

const CACHE_NAME = 'flagon-pack';
const PARALLEL_FETCHES = 4;
const MEMORY_LIMIT = 64 * 1024 * 1024;
// files taken this early are loaded before the next start
const BOOT_MILLIS = 60_000;
const BOOT_FILES = 32;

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
    // insertion order is recency
    private readonly arrived = new Map<string, ArrayBuffer>();
    private arrivedBytes = 0;
    private readonly queue: string[] = [];
    private readonly missed = new Set<string>();
    private readonly loading = new Set<string>();
    private readonly booted: string[] = [];
    private readonly bootEnds = Date.now() + BOOT_MILLIS;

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
                this.forget(hash);
            }
        }
        void this.evictExcept(keep);
    }

    take(hash: string): ArrayBuffer | null {
        this.noteBoot(hash);
        const file = this.arrived.get(hash);
        if (file) {
            this.arrived.delete(hash);
            this.arrived.set(hash, file);
            return file;
        }
        this.missed.add(hash);
        this.moveToFront(hash);
        void this.drain();
        return null;
    }

    async preloadBoot(): Promise<void> {
        const cache = this.cache;
        if (!cache) {
            return;
        }
        try {
            const listed = await cache.match(this.bootUrl());
            const hashes: unknown = listed ? await listed.json() : [];
            if (!Array.isArray(hashes)) {
                return;
            }
            await Promise.all(
                hashes.map(async (hash: unknown) => {
                    if (typeof hash === 'string') {
                        const cached = await cache.match(this.base + hash);
                        if (cached) {
                            this.remember(hash, await cached.arrayBuffer());
                        }
                    }
                }),
            );
        } catch {
            // streams instead
        }
    }

    private hashOf(url: string): string {
        return url.slice(this.base.length);
    }

    // beside the files, so evictExcept keeps it
    private bootUrl(): string {
        return this.base.replace(/\.files\/$/, '.boot');
    }

    private noteBoot(hash: string): void {
        if (
            !this.cache ||
            this.booted.length >= BOOT_FILES ||
            Date.now() > this.bootEnds ||
            this.booted.includes(hash)
        ) {
            return;
        }
        this.booted.push(hash);
        this.cache.put(this.bootUrl(), Response.json(this.booted)).catch(() => {});
    }

    private moveToFront(hash: string): void {
        const at = this.queue.indexOf(hash);
        if (at > 0) {
            this.queue.splice(at, 1);
        }
        if (at !== 0) {
            this.queue.unshift(hash);
        }
    }

    // a missed file evicts others; streaming only fills free room
    private remember(hash: string, file: ArrayBuffer): void {
        if (this.arrived.has(hash)) {
            return;
        }
        if (!this.missed.delete(hash) && this.arrivedBytes + file.byteLength > MEMORY_LIMIT) {
            return;
        }
        this.arrived.set(hash, file);
        this.arrivedBytes += file.byteLength;
        for (const eldest of this.arrived.keys()) {
            if (this.arrivedBytes <= MEMORY_LIMIT || eldest === hash) {
                break;
            }
            this.forget(eldest);
        }
    }

    private forget(hash: string): void {
        const file = this.arrived.get(hash);
        if (file) {
            this.arrived.delete(hash);
            this.arrivedBytes -= file.byteLength;
        }
    }

    private async drain(): Promise<void> {
        for (let hash = this.queue.shift(); hash !== undefined; hash = this.queue.shift()) {
            // oxlint-disable-next-line no-await-in-loop -- one fetch per worker at a time
            await this.load(hash);
        }
    }

    private async load(hash: string): Promise<void> {
        if (this.arrived.has(hash) || this.loading.has(hash)) {
            return;
        }
        // nowhere to keep it
        if (!this.cache && !this.missed.has(hash) && this.arrivedBytes >= MEMORY_LIMIT) {
            return;
        }
        const url = this.base + hash;
        this.loading.add(hash);
        try {
            const cached = await this.cache?.match(url);
            if (cached) {
                this.remember(hash, await cached.arrayBuffer());
                return;
            }
            const response = await fetch(url);
            if (!isServed(response)) {
                console.warn(`flagon: ${url} answered ${response.status}`);
                return;
            }
            this.cache?.put(url, response.clone()).catch(() => {});
            this.remember(hash, await response.arrayBuffer());
        } catch (failure) {
            console.warn(`flagon: could not fetch ${url}: ${messageOf(failure)}`);
        } finally {
            this.loading.delete(hash);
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
        const preloaded = loose.preloadBoot();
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
