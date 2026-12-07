package java.time;

import java.io.Serializable;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.time.temporal.TemporalQueries;
import java.time.temporal.TemporalQuery;

public final class OffsetTime implements TemporalAccessor, Comparable<OffsetTime>, Serializable {

    private final LocalTime time;
    private final ZoneOffset offset;

    private OffsetTime(LocalTime time, ZoneOffset offset) {
        this.time = time;
        this.offset = offset;
    }

    public static OffsetTime of(LocalTime time, ZoneOffset offset) {
        if (time == null || offset == null) {
            throw new NullPointerException();
        }
        return new OffsetTime(time, offset);
    }

    public static OffsetTime of(int hour, int minute, int second, int nano, ZoneOffset offset) {
        return of(LocalTime.of(hour, minute, second, nano), offset);
    }

    public static OffsetTime now() {
        return OffsetDateTime.now().toOffsetTime();
    }

    public ZoneOffset getOffset() {
        return offset;
    }

    public LocalTime toLocalTime() {
        return time;
    }

    public int getHour() {
        return time.getHour();
    }

    public int getMinute() {
        return time.getMinute();
    }

    public int getSecond() {
        return time.getSecond();
    }

    public int getNano() {
        return time.getNano();
    }

    public OffsetDateTime atDate(LocalDate date) {
        return OffsetDateTime.of(date, time, offset);
    }

    @Override
    public boolean isSupported(TemporalField field) {
        return field == ChronoField.OFFSET_SECONDS || time.isSupported(field);
    }

    @Override
    public long getLong(TemporalField field) {
        return field == ChronoField.OFFSET_SECONDS ? offset.getTotalSeconds() : time.getLong(field);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <R> R query(TemporalQuery<R> query) {
        if (query == TemporalQueries.offset() || query == TemporalQueries.zone()) {
            return (R) offset;
        }
        if (query == TemporalQueries.localTime()) {
            return (R) time;
        }
        if (query == TemporalQueries.localDate() || query == TemporalQueries.chronology()) {
            return null;
        }
        return TemporalAccessor.super.query(query);
    }

    @Override
    public int compareTo(OffsetTime other) {
        long a = time.toNanoOfDay() - offset.getTotalSeconds() * 1_000_000_000L;
        long b = other.time.toNanoOfDay() - other.offset.getTotalSeconds() * 1_000_000_000L;
        int compared = Long.compare(a, b);
        return compared != 0 ? compared : time.compareTo(other.time);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof OffsetTime that && time.equals(that.time)
                && offset.equals(that.offset);
    }

    @Override
    public int hashCode() {
        return time.hashCode() ^ offset.hashCode();
    }

    @Override
    public String toString() {
        return time.toString() + offset.toString();
    }
}
