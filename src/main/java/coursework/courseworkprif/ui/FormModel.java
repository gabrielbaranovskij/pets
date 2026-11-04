package coursework.courseworkprif.ui;

import coursework.courseworkprif.hibernate.DataAccessException;
import coursework.courseworkprif.ui.FieldSpec.Kind;
import coursework.courseworkprif.utils.PasswordUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * UI-free form logic. Raw inputs are keyed by field label: String for text-like kinds (dates as yyyy-MM-dd,
 * times as HH:mm, date-times as "uuuu-MM-dd HH:mm"), Boolean, Enum, Set, entity, List.
 * Everything is parsed and validated first; the entity is only changed when there are no problems.
 */
public final class FormModel<T> {

    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final int MIN_PASSWORD = 4;
    private static final int TEXT_LIMIT = 255;
    private static final int AREA_LIMIT = 2000;

    final List<FieldSpec<T>> specs;
    private final Operations<T> operations;

    public FormModel(List<FieldSpec<T>> specs, Operations<T> operations) {
        this.specs = specs;
        this.operations = operations;
    }

    public record Parsed(Map<String, Object> values, List<String> errors) {
    }

    public Parsed parse(T entity, boolean creating, Map<String, Object> raw) {
        Map<String, Object> values = new LinkedHashMap<>();
        List<String> errors = new ArrayList<>();
        Set<String> failed = new HashSet<>();
        for (FieldSpec<T> spec : specs) {
            try {
                values.put(spec.label, parseOne(spec, raw.get(spec.label), creating));
            } catch (InputException e) {
                errors.add(spec.label + ": " + e.getMessage());
                failed.add(spec.label);
            }
        }
        FieldSpec.Values all = new FieldSpec.Values(values, entity);
        for (FieldSpec<T> spec : specs) {
            if (failed.contains(spec.label)) {
                continue;
            }
            for (FieldSpec.Check check : spec.checks) {
                String problem = check.test(values.get(spec.label), all);
                if (problem != null) {
                    errors.add(spec.label + ": " + problem);
                }
            }
        }
        return new Parsed(values, errors);
    }

    /** Validates, applies and persists. Returns null on success, otherwise the text to show the user. */
    public String save(T entity, boolean creating, Map<String, Object> raw) {
        Parsed parsed = parse(entity, creating, raw);
        if (!parsed.errors().isEmpty()) {
            return String.join("\n", parsed.errors());
        }
        apply(entity, parsed.values());
        try {
            return creating ? createWithLinks(entity) : persistUpdate(entity);
        } catch (DataAccessException | IllegalStateException e) {
            return e.getMessage();
        }
    }

    private String persistUpdate(T entity) {
        operations.update(entity);
        return null;
    }

    private String createWithLinks(T entity) {
        Map<FieldSpec<T>, Object> links = detachCascadedLinks(entity);
        T created = operations.create(entity);
        if (links.values().stream().allMatch(java.util.Objects::isNull)) {
            return null;
        }
        links.forEach((spec, value) -> spec.setter.accept(created, value));
        try {
            operations.update(created);
            return null;
        } catch (DataAccessException | IllegalStateException e) {
            String undo = undoCreate(created);
            return "Could not link the chosen existing row: " + e.getMessage() + undo;
        }
    }

    private String undoCreate(T created) {
        try {
            operations.delete(Entities.id(created));
            return "\nThe new row was not saved.";
        } catch (RuntimeException e) {
            return "\nThe new row was saved without the link and could not be removed: " + e.getMessage();
        }
    }

    private Map<FieldSpec<T>, Object> detachCascadedLinks(T entity) {
        Map<FieldSpec<T>, Object> links = new HashMap<>();
        for (FieldSpec<T> spec : specs) {
            if (spec.cascaded) {
                links.put(spec, spec.getter.apply(entity));
                spec.setter.accept(entity, null);
            }
        }
        return links;
    }

    private void apply(T entity, Map<String, Object> values) {
        for (FieldSpec<T> spec : specs) {
            Object value = values.get(spec.label);
            if (spec.kind == Kind.PASSWORD) {
                if (value != null) {
                    spec.setter.accept(entity, PasswordUtils.hash((String) value));
                }
            } else if (value instanceof Set<?> set) {
                spec.setter.accept(entity, new HashSet<>(set));
            } else if (value instanceof List<?> list) {
                spec.setter.accept(entity, new ArrayList<>(list));
            } else {
                spec.setter.accept(entity, value);
            }
        }
    }

    private Object parseOne(FieldSpec<T> spec, Object raw, boolean creating) {
        return switch (spec.kind) {
            case TEXT, FILE -> text(spec, raw, TEXT_LIMIT);
            case TEXT_AREA -> text(spec, raw, AREA_LIMIT);
            case PASSWORD -> password(spec, raw, creating);
            case INT -> number(spec, raw, true);
            case DOUBLE -> number(spec, raw, false);
            case BOOL -> Boolean.TRUE.equals(raw);
            case DATE -> temporal(spec, raw, "a date as yyyy-MM-dd", LocalDate::parse);
            case TIME -> temporal(spec, raw, "a time as HH:mm (24 hour)", s -> LocalTime.parse(s, TIME));
            case DATE_TIME -> temporal(spec, raw, "both a date and a time as HH:mm",
                    s -> LocalDateTime.parse(s, DATE_TIME));
            case ENUM, ENTITY -> chosen(spec, raw);
            case ENUM_SET, ENTITY_LIST -> chosenMany(spec, raw);
        };
    }

    private String blankToNull(Object raw) {
        String text = raw == null ? "" : raw.toString().trim();
        return text.isEmpty() ? null : text;
    }

    private String text(FieldSpec<T> spec, Object raw, int limit) {
        String text = blankToNull(raw);
        requireIf(spec, text);
        if (text != null && text.length() > limit) {
            throw new InputException("is too long (maximum " + limit + " characters)");
        }
        return text;
    }

    private String password(FieldSpec<T> spec, Object raw, boolean creating) {
        String text = raw == null ? "" : raw.toString();
        if (text.isEmpty()) {
            if (creating) {
                throw new InputException("is required");
            }
            return null;
        }
        if (text.length() < MIN_PASSWORD) {
            throw new InputException("must have at least " + MIN_PASSWORD + " characters");
        }
        return text;
    }

    private Number number(FieldSpec<T> spec, Object raw, boolean whole) {
        String text = blankToNull(raw);
        requireIf(spec, text);
        if (text == null) {
            return null;
        }
        try {
            if (whole) {
                return Integer.valueOf(text);
            }
            double value = Double.parseDouble(text.replace(',', '.'));
            if (!Double.isFinite(value)) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InputException("must be " + (whole ? "a whole number" : "a number"));
        }
    }

    private Object temporal(FieldSpec<T> spec, Object raw, String expected, java.util.function.Function<String, Object> parser) {
        String text = blankToNull(raw);
        requireIf(spec, text);
        if (text == null) {
            return null;
        }
        try {
            return parser.apply(text);
        } catch (DateTimeParseException e) {
            throw new InputException("must be " + expected);
        }
    }

    private Object chosen(FieldSpec<T> spec, Object raw) {
        requireIf(spec, raw);
        return raw;
    }

    private Object chosenMany(FieldSpec<T> spec, Object raw) {
        if (raw == null) {
            return spec.kind == Kind.ENUM_SET ? new HashSet<>() : new ArrayList<>();
        }
        return raw;
    }

    private void requireIf(FieldSpec<T> spec, Object value) {
        if (spec.required && value == null) {
            throw new InputException("is required");
        }
    }

    private static final class InputException extends RuntimeException {
        InputException(String message) {
            super(message);
        }
    }
}
