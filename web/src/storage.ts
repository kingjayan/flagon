// storage throws when site data is blocked

type Area = 'local' | 'session';

function storageOf(area: Area): Storage {
    return area === 'local' ? localStorage : sessionStorage;
}

export function loadText(area: Area, key: string): string | null {
    try {
        return storageOf(area).getItem(key);
    } catch {
        return null;
    }
}

export function loadList<T>(area: Area, key: string): T[] {
    try {
        const stored: unknown = JSON.parse(loadText(area, key) ?? '[]');
        return Array.isArray(stored) ? (stored as T[]) : [];
    } catch {
        return [];
    }
}

export function store(area: Area, key: string, value: string): void {
    try {
        storageOf(area).setItem(key, value);
    } catch {
        // quota or blocked
    }
}
