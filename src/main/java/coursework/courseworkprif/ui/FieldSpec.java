package coursework.courseworkprif.ui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Describes one editable field of entity T: how to read, write, display and validate it. */
public final class FieldSpec<T> {

    public enum Kind {
        TEXT, TEXT_AREA, PASSWORD, INT, DOUBLE, BOOL, DATE, TIME, DATE_TIME, ENUM, ENUM_SET, ENTITY, ENTITY_LIST, FILE
    }

    /** Extra rule on the parsed value (may be null); returns a problem text or null. */
    public interface Check {
        String test(Object value, Values all);
    }

    /** Parsed values of the whole form by label, plus the entity being edited. */
    public static final class Values {
        private final Map<String, Object> byLabel;
        private final Object entity;

        Values(Map<String, Object> byLabel, Object entity) {
            this.byLabel = byLabel;
            this.entity = entity;
        }

        public Object get(String label) {
            return byLabel.get(label);
        }

        public Object entity() {
            return entity;
        }
    }

    /** A method reference or lambda that can be inspected to find the entity attribute behind the field. */
    public interface Getter<T, V> extends Function<T, V>, java.io.Serializable {
    }

    final String label;
    final Kind kind;
    final boolean required;
    final Function<T, ?> getter;
    final BiConsumer<T, Object> setter;
    final List<Check> checks = new ArrayList<>();
    Class<?> type;
    String attribute;
    Predicate<Object> filter = item -> true;
    boolean cascaded;
    boolean ranged;
    private String property;

    private FieldSpec(String label, Kind kind, boolean required, Function<T, ?> getter, BiConsumer<T, Object> setter) {
        this.label = label;
        this.kind = kind;
        this.required = required;
        this.getter = getter;
        this.setter = setter;
    }

    @SuppressWarnings("unchecked")
    private static <T, V> FieldSpec<T> of(String label, Kind kind, boolean required, Getter<T, V> getter,
                                          BiConsumer<T, V> setter) {
        return new FieldSpec<>(label, kind, required, getter, (t, o) -> setter.accept(t, (V) o));
    }

    public static <T> FieldSpec<T> text(String label, boolean required, Getter<T, String> g, BiConsumer<T, String> s) {
        return of(label, Kind.TEXT, required, g, s);
    }

    public static <T> FieldSpec<T> area(String label, boolean required, Getter<T, String> g, BiConsumer<T, String> s) {
        return of(label, Kind.TEXT_AREA, required, g, s);
    }

    public static <T> FieldSpec<T> file(String label, boolean required, Getter<T, String> g, BiConsumer<T, String> s) {
        return of(label, Kind.FILE, required, g, s);
    }

    /** Required on create only; an empty value on edit keeps the stored hash. The setter receives the BCrypt hash. */
    public static <T> FieldSpec<T> password(String label, BiConsumer<T, String> hashSetter) {
        return of(label, Kind.PASSWORD, true, t -> null, hashSetter);
    }

    public static <T> FieldSpec<T> integer(String label, boolean required, Getter<T, Integer> g, BiConsumer<T, Integer> s) {
        return of(label, Kind.INT, required, g, s);
    }

    public static <T> FieldSpec<T> decimal(String label, boolean required, Getter<T, Double> g, BiConsumer<T, Double> s) {
        return of(label, Kind.DOUBLE, required, g, s);
    }

    public static <T> FieldSpec<T> bool(String label, Getter<T, Boolean> g, BiConsumer<T, Boolean> s) {
        return of(label, Kind.BOOL, false, g, s);
    }

    public static <T> FieldSpec<T> date(String label, boolean required, Getter<T, LocalDate> g, BiConsumer<T, LocalDate> s) {
        return of(label, Kind.DATE, required, g, s);
    }

    public static <T> FieldSpec<T> time(String label, boolean required, Getter<T, LocalTime> g, BiConsumer<T, LocalTime> s) {
        return of(label, Kind.TIME, required, g, s);
    }

    public static <T> FieldSpec<T> dateTime(String label, boolean required, Getter<T, LocalDateTime> g,
                                            BiConsumer<T, LocalDateTime> s) {
        return of(label, Kind.DATE_TIME, required, g, s);
    }

    public static <T, E extends Enum<E>> FieldSpec<T> choice(String label, boolean required, Class<E> enumType,
                                                             Getter<T, E> g, BiConsumer<T, E> s) {
        FieldSpec<T> spec = of(label, Kind.ENUM, required, g, s);
        spec.type = enumType;
        return spec;
    }

    public static <T, E extends Enum<E>> FieldSpec<T> choices(String label, Class<E> enumType,
                                                              Getter<T, Set<E>> g, BiConsumer<T, Set<E>> s) {
        FieldSpec<T> spec = of(label, Kind.ENUM_SET, false, g, s);
        spec.type = enumType;
        return spec;
    }

    /** ComboBox filled from the database; attribute is the JPA attribute name, loaded together with the row. */
    public static <T, E> FieldSpec<T> entity(String label, boolean required, String attribute, Class<E> entityType,
                                             Getter<T, E> g, BiConsumer<T, E> s) {
        FieldSpec<T> spec = of(label, Kind.ENTITY, required, g, s);
        spec.type = entityType;
        spec.attribute = attribute;
        return spec;
    }

    public static <T, E> FieldSpec<T> entities(String label, Class<E> entityType,
                                               Getter<T, List<E>> g, BiConsumer<T, List<E>> s) {
        FieldSpec<T> spec = of(label, Kind.ENTITY_LIST, false, g, s);
        spec.type = entityType;
        return spec;
    }

    /** Adds a min and max filter in the table filter bar (numeric fields). */
    public FieldSpec<T> range() {
        this.ranged = true;
        return this;
    }

    /**
     * Name of the JPA attribute (Lombok getter getFoo or isFoo; the field may be foo or isFoo).
     * Found from the getter method reference, so it only works for method references.
     */
    String property(Class<?> entityType) {
        if (attribute != null) {
            return attribute;
        }
        if (property == null) {
            property = findProperty(entityType);
        }
        return property;
    }

    private String findProperty(Class<?> entityType) {
        String method;
        try {
            java.lang.reflect.Method replace = getter.getClass().getDeclaredMethod("writeReplace");
            replace.setAccessible(true);
            method = ((java.lang.invoke.SerializedLambda) replace.invoke(getter)).getImplMethodName();
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Field '" + label + "' needs a method reference getter to be filterable", e);
        }
        String bare = method.replaceFirst("^(get|is)", "");
        String lower = bare.isEmpty() ? bare : Character.toLowerCase(bare.charAt(0)) + bare.substring(1);
        for (String candidate : List.of(lower, Character.toLowerCase(method.charAt(0)) + method.substring(1))) {
            for (Class<?> c = entityType; c != null; c = c.getSuperclass()) {
                try {
                    c.getDeclaredField(candidate);
                    return candidate;
                } catch (NoSuchFieldException ignored) {
                    // try the superclass
                }
            }
        }
        throw new IllegalStateException("No attribute for getter " + method + " of " + entityType.getSimpleName());
    }

    public FieldSpec<T> check(Check check) {
        checks.add(check);
        return this;
    }

    /** Only items passing the predicate are offered in the ComboBox. */
    @SuppressWarnings("unchecked")
    public <E> FieldSpec<T> filter(Predicate<E> predicate) {
        this.filter = item -> predicate.test((E) item);
        return this;
    }

    /** The target cascades PERSIST: an existing row can only be linked after the owner is created. */
    public FieldSpec<T> cascaded() {
        this.cascaded = true;
        return this;
    }

    public String label() {
        return label;
    }

    public Kind kind() {
        return kind;
    }

    String display(T entity) {
        return kind == Kind.PASSWORD ? "" : show(getter.apply(entity));
    }

    static String show(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Boolean flag) {
            return flag ? "Yes" : "No";
        }
        if (value instanceof Collection<?> items) {
            return items.stream().map(FieldSpec::show).collect(Collectors.joining(", "));
        }
        if (value instanceof LocalDateTime time) {
            return time.toString().replace('T', ' ');
        }
        if (value instanceof Enum<?> || value instanceof Number || value instanceof Temporal
                || value instanceof String) {
            return clip(value.toString());
        }
        return clip(Entities.label(value));
    }

    private static String clip(String text) {
        String flat = text.replace('\n', ' ');
        return flat.length() > 80 ? flat.substring(0, 80) + "..." : flat;
    }

    public static Check atLeast(double min) {
        return (v, all) -> v instanceof Number n && n.doubleValue() < min ? "must be at least " + num(min) : null;
    }

    public static Check between(double min, double max) {
        return (v, all) -> v instanceof Number n && (n.doubleValue() < min || n.doubleValue() > max)
                ? "must be between " + num(min) + " and " + num(max) : null;
    }

    public static Check contains(String part) {
        return (v, all) -> v instanceof String s && !s.contains(part) ? "must contain " + part : null;
    }

    public static Check matches(String regex, String message) {
        Pattern pattern = Pattern.compile(regex);
        return (v, all) -> v instanceof String s && !pattern.matcher(s).matches() ? message : null;
    }

    public static Check notInFuture() {
        return (v, all) -> v instanceof LocalDate d && d.isAfter(LocalDate.now()) ? "cannot be in the future" : null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Check after(String otherLabel) {
        return (v, all) -> v instanceof Comparable c && all.get(otherLabel) != null
                && c.compareTo(all.get(otherLabel)) <= 0 ? "must be after " + otherLabel : null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Check notBefore(String otherLabel) {
        return (v, all) -> v instanceof Comparable c && all.get(otherLabel) != null
                && c.compareTo(all.get(otherLabel)) < 0 ? "must not be before " + otherLabel : null;
    }

    /** Fails when this field and all the listed fields are empty. */
    public static Check oneOf(String... otherLabels) {
        return (v, all) -> {
            boolean any = v != null;
            for (String other : otherLabels) {
                any |= all.get(other) != null;
            }
            return any ? null : "fill this or one of: " + String.join(", ", otherLabels);
        };
    }

    private static String num(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
