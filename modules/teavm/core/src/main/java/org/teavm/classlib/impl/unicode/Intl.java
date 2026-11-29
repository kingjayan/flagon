// flagon: java.text and java.time read the page's Intl; one-expression scripts need no eval
package org.teavm.classlib.impl.unicode;

import java.util.HashMap;
import java.util.Map;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSArrayReader;
import org.teavm.jso.core.JSObjects;
import org.teavm.jso.core.JSString;

public final class Intl {
    private static final Map<String, JSObject> formats = new HashMap<>();

    private Intl() {
    }

    interface Part extends JSObject {
        @JSProperty
        String getType();

        @JSProperty
        String getValue();
    }

    interface Formatter extends JSObject {
        JSArrayReader<Part> formatToParts(double value);

        String format(double value);

        Options resolvedOptions();
    }

    interface Options extends JSObject {
        @JSProperty
        int getMinimumFractionDigits();

        @JSProperty
        int getMaximumFractionDigits();

        @JSProperty
        String getTimeZone();
    }

    interface Names extends JSObject {
        JSObject of(String code);
    }

    interface Collator extends JSObject {
        int compare(String a, String b);
    }

    interface LocaleTag extends JSObject {
        LocaleTag maximize();

        @JSProperty
        String getBaseName();
    }

    @JSBody(script = "return Intl.DateTimeFormat;")
    private static native JSObject dateTimeFormat();

    @JSBody(script = "return Intl.NumberFormat;")
    private static native JSObject numberFormat();

    @JSBody(script = "return Intl.DisplayNames;")
    private static native JSObject displayNames();

    @JSBody(script = "return Intl.Collator;")
    private static native JSObject collator();

    @JSBody(script = "return Intl.Locale;")
    private static native JSObject locale();

    private static JSObject type(String name) {
        switch (name) {
            case "DateTimeFormat":
                return dateTimeFormat();
            case "NumberFormat":
                return numberFormat();
            case "DisplayNames":
                return displayNames();
            case "Collator":
                return collator();
            default:
                return locale();
        }
    }

    @JSBody(params = { "type", "args" }, script = "return Reflect.construct(type, args);")
    private static native JSObject construct(JSObject type, JSArray<JSObject> args);

    @JSBody(script = "return {};")
    private static native JSObject object();

    @JSBody(params = { "target", "key", "value" }, script = "Reflect.set(target, key, value);")
    private static native void set(JSObject target, String key, String value);

    @JSBody(params = "tag", script = "return Intl.getCanonicalLocales(tag);")
    private static native JSArrayReader<JSString> canonical(String tag);

    private static JSObject make(String type, String tag, String... options) {
        JSObject settings = object();
        for (int i = 0; i + 1 < options.length; i += 2) {
            set(settings, options[i], options[i + 1]);
        }
        JSArray<JSObject> args = JSArray.create();
        args.push(JSString.valueOf(tag));
        args.push(settings);
        return construct(type(type), args);
    }

    private static Formatter formatter(String type, String tag, String... options) {
        StringBuilder key = new StringBuilder(type).append(' ').append(tag);
        for (String option : options) {
            key.append(' ').append(option);
        }
        return cached(key.toString(), type, tag, options).cast();
    }

    // plain get/put: lambda apply can pause and make this async
    private static JSObject cached(String key, String type, String tag, String... options) {
        JSObject found = formats.get(key);
        if (found == null) {
            found = make(type, tag, options);
            formats.put(key, found);
        }
        return found;
    }

    private static String part(JSArrayReader<Part> parts, String type) {
        for (int i = 0; i < parts.getLength(); i++) {
            if (parts.get(i).getType().equals(type)) {
                return parts.get(i).getValue();
            }
        }
        return "";
    }

    private static String[] flatten(JSArrayReader<Part> parts, int extra) {
        String[] out = new String[parts.getLength() * 2 + extra];
        for (int i = 0; i < parts.getLength(); i++) {
            out[i * 2] = parts.get(i).getType();
            out[i * 2 + 1] = parts.get(i).getValue();
        }
        return out;
    }

    private static double utc(int year, int month, int day, int hour) {
        int y = month <= 2 ? year - 1 : year;
        int era = Math.floorDiv(y, 400);
        int yearOfEra = y - era * 400;
        int dayOfYear = (153 * (month + (month > 2 ? -3 : 9)) + 2) / 5 + day - 1;
        int dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear;
        long days = era * 146097L + dayOfEra - 719468;
        return (days * 24 + hour) * 3600000.0;
    }

    public static String canonicalTag(String tag) {
        try {
            JSArrayReader<JSString> tags = canonical(tag);
            return tags.getLength() > 0 ? tags.get(0).stringValue() : "und";
        } catch (RuntimeException refused) {
            return "und";
        }
    }

    public static String likelySubtags(String tag) {
        try {
            JSArray<JSObject> args = JSArray.create();
            args.push(JSString.valueOf(tag));
            return construct(locale(), args).<LocaleTag>cast().maximize().getBaseName();
        } catch (RuntimeException refused) {
            return tag;
        }
    }

    public static String[] names(String tag, String field, String width) {
        double[] at;
        Formatter format;
        switch (field) {
            case "month":
                at = new double[12];
                for (int m = 0; m < 12; m++) {
                    at[m] = utc(2001, m + 1, 15, 0);
                }
                format = formatter("DateTimeFormat", tag, "timeZone", "UTC", "month", width, "day",
                        "numeric");
                break;
            case "weekday":
                at = new double[7];
                for (int d = 0; d < 7; d++) {
                    at[d] = utc(2001, 1, 7 + d, 0);
                }
                format = formatter("DateTimeFormat", tag, "timeZone", "UTC", "weekday", width);
                break;
            case "era":
                at = new double[] { utc(-100, 1, 1, 0), utc(2001, 1, 1, 0) };
                format = formatter("DateTimeFormat", tag, "timeZone", "UTC", "era", width, "year",
                        "numeric");
                break;
            default:
                at = new double[] { utc(2001, 1, 1, 1), utc(2001, 1, 1, 13) };
                format = formatter("DateTimeFormat", tag, "timeZone", "UTC", "hour", "numeric",
                        "hourCycle", "h12");
                break;
        }
        String[] names = new String[at.length];
        for (int i = 0; i < at.length; i++) {
            names[i] = part(format.formatToParts(at[i]), field);
        }
        return names;
    }

    public static String[] dateParts(String tag, String dateStyle, String timeStyle) {
        Formatter format;
        if (dateStyle.isEmpty()) {
            format = formatter("DateTimeFormat", tag, "timeZone", "UTC", "numberingSystem", "latn",
                    "timeStyle", timeStyle);
        } else if (timeStyle.isEmpty()) {
            format = formatter("DateTimeFormat", tag, "timeZone", "UTC", "numberingSystem", "latn",
                    "dateStyle", dateStyle);
        } else {
            format = formatter("DateTimeFormat", tag, "timeZone", "UTC", "numberingSystem", "latn",
                    "dateStyle", dateStyle, "timeStyle", timeStyle);
        }
        return flatten(format.formatToParts(utc(2006, 1, 2, 15) + 245000), 0);
    }

    public static String[] numberParts(String tag, String style) {
        Formatter format;
        if (style.equals("scientific")) {
            format = formatter("NumberFormat", tag, "numberingSystem", "latn", "notation", style);
        } else if (style.equals("currency")) {
            format = formatter("NumberFormat", tag, "numberingSystem", "latn", "style", style,
                    "currency", "USD");
        } else {
            format = formatter("NumberFormat", tag, "numberingSystem", "latn", "style", style);
        }
        JSArrayReader<Part> parts = format.formatToParts(style.equals("percent") ? -12345.67
                : -1234567.891);
        String[] out = flatten(parts, 8);
        int at = parts.getLength() * 2;
        Options resolved = format.resolvedOptions();
        out[at] = "minimumFractionDigits";
        out[at + 1] = String.valueOf(resolved.getMinimumFractionDigits());
        out[at + 2] = "maximumFractionDigits";
        out[at + 3] = String.valueOf(resolved.getMaximumFractionDigits());
        out[at + 4] = "infinity";
        out[at + 5] = format.format(Double.POSITIVE_INFINITY);
        out[at + 6] = "nan";
        out[at + 7] = format.format(Double.NaN);
        return out;
    }

    public static String currencySymbol(String tag, String code) {
        try {
            Formatter format = formatter("NumberFormat", tag, "style", "currency", "currency", code);
            String symbol = part(format.formatToParts(1), "currency");
            return symbol.isEmpty() ? code : symbol;
        } catch (RuntimeException refused) {
            return code;
        }
    }

    public static String displayName(String tag, String type, String code) {
        try {
            Names names = cached("DisplayNames " + tag + " " + type, "DisplayNames", tag, "type",
                    type, "fallback", "none").cast();
            JSObject name = names.of(code);
            return JSObjects.isUndefined(name) ? null : name.<JSString>cast().stringValue();
        } catch (RuntimeException refused) {
            return null;
        }
    }

    public static String zoneName(String tag, String zone, String style, double millis) {
        try {
            Formatter format = formatter("DateTimeFormat", tag, "timeZone", zone, "timeZoneName",
                    style);
            String name = part(format.formatToParts(millis), "timeZoneName");
            return name.isEmpty() ? null : name;
        } catch (RuntimeException refused) {
            return null;
        }
    }

    public static int offsetSeconds(String zone, double millis) {
        String name;
        try {
            Formatter format = formatter("DateTimeFormat", "en-US", "timeZone", zone,
                    "timeZoneName", "longOffset");
            name = part(format.formatToParts(millis), "timeZoneName");
        } catch (RuntimeException refused) {
            return Integer.MIN_VALUE;
        }
        // GMT, GMT+05:30, GMT-08:00, GMT+05:45:12; minus or hyphen
        int sign = name.indexOf('+') >= 0 ? 1 : -1;
        int at = Math.max(name.indexOf('+'), Math.max(name.indexOf('-'), name.indexOf('−')));
        if (at < 0) {
            return 0;
        }
        String[] fields = name.substring(at + 1).split(":");
        int seconds = 0;
        for (int i = 0; i < fields.length && i < 3; i++) {
            seconds = seconds * 60 + Integer.parseInt(fields[i]);
        }
        for (int i = fields.length; i < 3; i++) {
            seconds *= 60;
        }
        return sign * seconds;
    }

    public static String systemZone() {
        String zone = formatter("DateTimeFormat", "en-US").resolvedOptions().getTimeZone();
        return zone != null ? zone : "UTC";
    }

    public static int compare(String tag, String sensitivity, String a, String b) {
        Collator collator = cached("Collator " + tag + " " + sensitivity, "Collator", tag,
                "sensitivity", sensitivity).cast();
        return collator.compare(a, b);
    }
}
