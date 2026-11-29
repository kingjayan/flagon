import { marked } from 'marked';

const PAGES = [
    { id: 'start', title: 'Getting started' },
    { id: 'packaging', title: 'Packaging' },
    { id: 'compatibility', title: 'Compatibility' },
    { id: 'architecture', title: 'Architecture' },
    { id: 'api', title: 'API reference' },
] as const;

const SOURCES = import.meta.glob<string>('../docs/*.md', {
    query: '?raw',
    import: 'default',
    eager: true,
});

function slug(text: string): string {
    return text
        .toLowerCase()
        .replace(/<[^>]+>/g, '')
        .replace(/[^\p{L}\p{N}\s-]/gu, '')
        .trim()
        .replace(/\s+/g, '-');
}

function link(page: string, section = ''): string {
    return `?page=${page}${section ? `#${section}` : ''}`;
}

type Page = (typeof PAGES)[number];

function numberHeadings(article: HTMLElement): void {
    const taken = new Map<string, number>();
    for (const heading of article.querySelectorAll<HTMLElement>('h1, h2, h3, h4')) {
        const base = slug(heading.textContent ?? '');
        const seen = taken.get(base) ?? 0;
        taken.set(base, seen + 1);
        heading.id = seen ? `${base}-${seen}` : base;
    }
}

function rewriteMarkdownLinks(article: HTMLElement): void {
    for (const anchor of article.querySelectorAll<HTMLAnchorElement>('a[href]')) {
        const target = anchor.getAttribute('href')!.match(/^([\w-]+)\.md(?:#(.*))?$/);
        if (target) {
            anchor.href = link(target[1]!, target[2]);
        }
    }
}

function wrapTables(article: HTMLElement): void {
    for (const table of article.querySelectorAll('table')) {
        const frame = document.createElement('div');
        frame.className = 'table';
        table.replaceWith(frame);
        frame.append(table);
    }
}

function anchorTo(href: string, text: string | null): HTMLLIElement {
    const item = document.createElement('li');
    const anchor = document.createElement('a');
    anchor.href = href;
    anchor.textContent = text;
    item.append(anchor);
    return item;
}

function buildNav(current: Page, article: HTMLElement): void {
    const list = document.getElementById('pages')!;
    for (const page of PAGES) {
        const item = anchorTo(link(page.id), page.title);
        if (page === current) {
            item.firstElementChild!.setAttribute('aria-current', 'page');
            const sections = document.createElement('ul');
            for (const heading of article.querySelectorAll('h2')) {
                sections.append(anchorTo(`#${heading.id}`, heading.textContent));
            }
            item.append(sections);
        }
        list.append(item);
    }
}

function render(): void {
    const asked = new URLSearchParams(location.search).get('page');
    const page = PAGES.find((candidate) => candidate.id === asked) ?? PAGES[0];
    const article = document.getElementById('doc')!;
    article.innerHTML = marked.parse(SOURCES[`../docs/${page.id}.md`] ?? '', { async: false });
    document.title = `${page.title} · Flagon docs`;
    numberHeadings(article);
    rewriteMarkdownLinks(article);
    wrapTables(article);
    buildNav(page, article);
    if (location.hash) {
        document.getElementById(decodeURIComponent(location.hash.slice(1)))?.scrollIntoView();
    }
}

render();
