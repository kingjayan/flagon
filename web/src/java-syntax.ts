const KEYWORDS = new Set(
    (
        'abstract assert boolean break byte case catch char class const continue default do double ' +
        'else enum extends false final finally float for goto if implements import instanceof int ' +
        'interface long native new null package permits private protected public record return ' +
        'sealed short static strictfp super switch synchronized this throw throws transient true try ' +
        'var void volatile while yield'
    ).split(' '),
);

const JDK_NAMES = (
    'System out err println print printf format String StringBuilder append toString length ' +
    'charAt substring equals hashCode Math abs max min sqrt pow random Integer Long Double Float ' +
    'Boolean Character Object Arrays asList sort stream Collections List ArrayList Map HashMap ' +
    'Set HashSet Optional Iterator Comparator Thread Runnable sleep start join currentTimeMillis ' +
    'nanoTime Exception RuntimeException IllegalArgumentException IllegalStateException ' +
    'InterruptedException Override FunctionalInterface main args size add get put remove ' +
    'contains isEmpty forEach filter map collect toList'
).split(' ');

const TOKEN =
    /(\/\/[^\n]*|\/\*[\s\S]*?(?:\*\/|$))|("""[\s\S]*?(?:"""|$)|"(?:\\.|[^"\\\n])*"?|'(?:\\.|[^'\\\n])*'?)|(@[A-Za-z_]\w*)|\b(0[xX][\da-fA-F_]+[lL]?|0[bB][01_]+[lL]?|\d[\d_]*(?:\.[\d_]*)?(?:[eE][+-]?\d+)?[lLfFdD]?)|([A-Za-z_$][\w$]*)/g;

const escape = (text: string): string =>
    text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

const span = (kind: string, text: string): string => `<span class="${kind}">${escape(text)}</span>`;

export function highlightJava(source: string): string {
    let html = '';
    let at = 0;
    for (const match of source.matchAll(TOKEN)) {
        html += escape(source.slice(at, match.index));
        const [text, comment, string, annotation, number, word] = match;
        if (comment) {
            html += span('comment', text);
        } else if (string) {
            html += span('string', text);
        } else if (annotation || number) {
            html += span('literal', text);
        } else if (word && KEYWORDS.has(word)) {
            html += span('keyword', text);
        } else if (word && /^[A-Z]/.test(word)) {
            html += span('type', text);
        } else {
            html += escape(text);
        }
        at = match.index + text.length;
    }
    return html + escape(source.slice(at));
}

export function completions(source: string, prefix: string, limit = 8): string[] {
    const words = new Set([...KEYWORDS, ...JDK_NAMES]);
    for (const [word] of source.matchAll(/[A-Za-z_$][\w$]{2,}/g)) {
        words.add(word);
    }
    const lower = prefix.toLowerCase();
    const found = [...words].filter(
        (word) => word !== prefix && word.toLowerCase().startsWith(lower),
    );
    found.sort(
        (a, b) =>
            Number(!b.startsWith(prefix)) - Number(!a.startsWith(prefix)) ||
            a.length - b.length ||
            a.localeCompare(b),
    );
    return found.slice(0, limit);
}
