export function element<T extends Element = HTMLElement>(selector: string): T {
    const found = document.querySelector<T>(selector);
    if (found === null) {
        throw new Error(`page has no ${selector}`);
    }
    return found;
}
