import type http from 'node:http';

export const BULK_PROBE = '/flagon-net-bulk.bin';
export const BULK_PROBE_SIZE = 256 * 1024;

export const FLOOD = '/flagon-net-flood.bin';
export const FLOOD_SIZE = 32 * 1024 * 1024;

function bulkBody(): Buffer {
    const body = Buffer.alloc(BULK_PROBE_SIZE);
    for (let at = 0; at < body.length; at++) {
        body[at] = at % 251;
    }
    return body;
}

let bulk: Buffer | undefined;

function sendBulk(response: http.ServerResponse): void {
    bulk ??= bulkBody();
    response.writeHead(200, {
        'content-type': 'application/octet-stream',
        'content-length': String(bulk.length),
    });
    response.end(bulk);
}

function sendFlood(request: http.IncomingMessage, response: http.ServerResponse): void {
    if (request.method === 'POST') {
        let taken = 0;
        request.on('data', (chunk: Buffer) => {
            taken += chunk.length;
        });
        request.on('end', () => {
            const body = 'taken ' + taken;
            response.writeHead(200, {
                'content-type': 'text/plain',
                'content-length': String(body.length),
            });
            response.end(body);
        });
        return;
    }

    response.writeHead(200, {
        'content-type': 'application/octet-stream',
        'content-length': String(FLOOD_SIZE),
    });

    response.on('error', () => {});
    const chunk = Buffer.alloc(64 * 1024);
    let written = 0;
    const pump = (): void => {
        while (written < FLOOD_SIZE) {
            if (response.destroyed) {
                return;
            }
            written += chunk.length;
            if (!response.write(chunk)) {
                response.once('drain', pump);
                return;
            }
        }
        response.end();
    };
    pump();
}

export const HTTP_ECHO = '/flagon-http-echo';
export const HTTP_REDIRECT = '/flagon-http-redirect';
export const HTTP_SLOW = '/flagon-http-slow';

// echoes method, x-flagon and body; ?status= sets the status
function sendEcho(request: http.IncomingMessage, response: http.ServerResponse, url: URL): void {
    const chunks: Buffer[] = [];
    request.on('data', (chunk: Buffer) => chunks.push(chunk));
    request.on('end', () => {
        const marker = request.headers['x-flagon'] ?? '-';
        const body = `${request.method} ${String(marker)} ${Buffer.concat(chunks).toString('utf8')}`;
        response.writeHead(Number(url.searchParams.get('status') ?? '200'), {
            'content-type': 'text/plain; charset=utf-8',
            'x-echo': 'yes',
        });
        response.end(body);
    });
}

export function answerNetProbe(
    request: http.IncomingMessage,
    response: http.ServerResponse,
): boolean {
    const url = new URL(request.url ?? '/', 'http://site.invalid');
    const path = url.pathname;
    if (path === HTTP_ECHO) {
        sendEcho(request, response, url);
        return true;
    }
    if (path === HTTP_REDIRECT) {
        response.writeHead(302, { location: `${HTTP_ECHO}?from=redirect` });
        response.end();
        return true;
    }
    if (path === HTTP_SLOW) {
        setTimeout(() => sendEcho(request, response, url), 3000);
        return true;
    }
    if (path === BULK_PROBE) {
        sendBulk(response);
        return true;
    }
    if (path === FLOOD) {
        sendFlood(request, response);
        return true;
    }
    return false;
}
