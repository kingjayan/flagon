package java.text;

import java.util.Locale;

// simple rules, no dictionary: words split at letter runs, lines after spaces and hyphens,
// sentences after terminal punctuation and spaces
public abstract class BreakIterator implements Cloneable {
    public static final int DONE = -1;

    protected BreakIterator() {
    }

    public static BreakIterator getCharacterInstance() {
        return new Rules(Rules.CHARACTER);
    }

    public static BreakIterator getCharacterInstance(Locale locale) {
        return getCharacterInstance();
    }

    public static BreakIterator getWordInstance() {
        return new Rules(Rules.WORD);
    }

    public static BreakIterator getWordInstance(Locale locale) {
        return getWordInstance();
    }

    public static BreakIterator getLineInstance() {
        return new Rules(Rules.LINE);
    }

    public static BreakIterator getLineInstance(Locale locale) {
        return getLineInstance();
    }

    public static BreakIterator getSentenceInstance() {
        return new Rules(Rules.SENTENCE);
    }

    public static BreakIterator getSentenceInstance(Locale locale) {
        return getSentenceInstance();
    }

    public static Locale[] getAvailableLocales() {
        return new Locale[] {Locale.ROOT};
    }

    public abstract int first();

    public abstract int last();

    public abstract int next(int n);

    public abstract int next();

    public abstract int previous();

    public abstract int following(int offset);

    public int preceding(int offset) {
        int found = following(offset);
        while (found >= offset && found != DONE) {
            found = previous();
        }
        return found;
    }

    public boolean isBoundary(int offset) {
        if (offset == 0) {
            return true;
        }
        int found = following(offset - 1);
        return found == offset;
    }

    public abstract int current();

    public abstract CharacterIterator getText();

    public void setText(String text) {
        setText(new StringCharacterIterator(text));
    }

    public abstract void setText(CharacterIterator text);

    @Override
    public Object clone() {
        try {
            return super.clone();
        } catch (CloneNotSupportedException impossible) {
            throw new InternalError(impossible);
        }
    }

    private static final class Rules extends BreakIterator {
        static final int CHARACTER = 0;
        static final int WORD = 1;
        static final int LINE = 2;
        static final int SENTENCE = 3;

        private final int kind;
        private CharacterIterator text = new StringCharacterIterator("");
        private int[] bounds = {0};
        private int at;

        Rules(int kind) {
            this.kind = kind;
        }

        @Override
        public void setText(CharacterIterator text) {
            this.text = text;
            StringBuilder chars = new StringBuilder();
            for (char c = text.first(); c != CharacterIterator.DONE; c = text.next()) {
                chars.append(c);
            }
            int start = text.getBeginIndex();
            String s = chars.toString();
            int[] found = new int[s.length() + 1];
            int count = 0;
            found[count++] = start;
            for (int i = 1; i < s.length(); i++) {
                if (breaks(s, i)) {
                    found[count++] = start + i;
                }
            }
            if (!s.isEmpty()) {
                found[count++] = start + s.length();
            }
            bounds = java.util.Arrays.copyOf(found, count);
            at = 0;
        }

        private boolean breaks(String s, int i) {
            char before = s.charAt(i - 1);
            char after = s.charAt(i);
            switch (kind) {
                case CHARACTER:
                    return !(Character.isHighSurrogate(before) && Character.isLowSurrogate(after));
                case WORD:
                    return !(Character.isLetterOrDigit(before) && Character.isLetterOrDigit(after))
                            && !(Character.isHighSurrogate(before)
                                    && Character.isLowSurrogate(after));
                case LINE:
                    return (Character.isWhitespace(before) || before == '-')
                            && !Character.isWhitespace(after);
                default:
                    if (!Character.isWhitespace(before) || Character.isWhitespace(after)) {
                        return false;
                    }
                    int back = i - 1;
                    while (back > 0 && Character.isWhitespace(s.charAt(back))) {
                        back--;
                    }
                    char end = s.charAt(back);
                    return end == '.' || end == '!' || end == '?' || end == '\n';
            }
        }

        @Override
        public int first() {
            at = 0;
            return bounds[0];
        }

        @Override
        public int last() {
            at = bounds.length - 1;
            return bounds[at];
        }

        @Override
        public int next(int n) {
            int result = current();
            for (int step = 0; step < Math.abs(n) && result != DONE; step++) {
                result = n > 0 ? next() : previous();
            }
            return result;
        }

        @Override
        public int next() {
            if (at >= bounds.length - 1) {
                at = bounds.length - 1;
                return DONE;
            }
            return bounds[++at];
        }

        @Override
        public int previous() {
            if (at <= 0) {
                return DONE;
            }
            return bounds[--at];
        }

        @Override
        public int following(int offset) {
            for (int i = 0; i < bounds.length; i++) {
                if (bounds[i] > offset) {
                    at = i;
                    return bounds[i];
                }
            }
            at = bounds.length - 1;
            return DONE;
        }

        @Override
        public int current() {
            return bounds[at];
        }

        @Override
        public CharacterIterator getText() {
            return text;
        }
    }
}
