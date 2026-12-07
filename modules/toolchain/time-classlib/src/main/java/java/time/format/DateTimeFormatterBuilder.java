package java.time.format;

import java.time.temporal.TemporalField;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DateTimeFormatterBuilder {

    private final List<Object> parts = new ArrayList<>();
    private final List<Object> defaults = new ArrayList<>();
    private final StringBuilder description = new StringBuilder();

    public DateTimeFormatterBuilder() {
    }

    public DateTimeFormatterBuilder appendPattern(String pattern) {
        parts.add(DateTimeFormatter.patternPart(pattern));
        description.append(pattern);
        return this;
    }

    public DateTimeFormatterBuilder appendLiteral(char literal) {
        return appendLiteral(String.valueOf(literal));
    }

    public DateTimeFormatterBuilder appendLiteral(String literal) {
        parts.add(DateTimeFormatter.literalPart(literal));
        description.append('\'').append(literal.replace("'", "''")).append('\'');
        return this;
    }

    public DateTimeFormatterBuilder appendValue(TemporalField field) {
        return appendValue(field, 1, 19, SignStyle.NORMAL);
    }

    public DateTimeFormatterBuilder appendValue(TemporalField field, int width) {
        if (width < 1 || width > 19) {
            throw new IllegalArgumentException("The width must be from 1 to 19 inclusive but was "
                    + width);
        }
        return appendValue(field, width, width, SignStyle.NOT_NEGATIVE);
    }

    public DateTimeFormatterBuilder appendValue(TemporalField field, int min, int max,
                                                SignStyle style) {
        if (min < 1 || max > 19 || max < min) {
            throw new IllegalArgumentException("Invalid width " + min + ".." + max);
        }
        parts.add(DateTimeFormatter.valuePart(field, min, max, style));
        description.append("Value(").append(field).append(',').append(min).append(',').append(max)
                .append(',').append(style).append(')');
        return this;
    }

    public DateTimeFormatterBuilder parseDefaulting(TemporalField field, long value) {
        defaults.add(DateTimeFormatter.defaultPart(field, value));
        description.append("Default(").append(field).append(',').append(value).append(')');
        return this;
    }

    public DateTimeFormatter toFormatter() {
        return toFormatter(Locale.getDefault());
    }

    public DateTimeFormatter toFormatter(Locale locale) {
        List<Object> all = new ArrayList<>(parts);
        all.addAll(defaults);
        return DateTimeFormatter.built(description.toString(), all, locale);
    }
}
