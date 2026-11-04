package coursework.courseworkprif.ui;

import coursework.courseworkprif.ui.FieldSpec.Kind;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the filter bar state into a JPQL condition for the database. Only attribute paths and
 * named parameters appear in the condition; all user input is bound as parameters.
 */
final class TableFilter {

    private static final char ESCAPE = '!';

    record Query(String condition, Map<String, Object> params) {
    }

    private TableFilter() {
    }

    static boolean searchable(FieldSpec<?> spec) {
        return spec.kind == Kind.TEXT || spec.kind == Kind.TEXT_AREA || spec.kind == Kind.FILE;
    }

    static boolean choosable(FieldSpec<?> spec) {
        return spec.kind == Kind.ENUM || spec.kind == Kind.ENTITY || spec.kind == Kind.BOOL;
    }

    /**
     * @param text    case-insensitive substring searched in every string column (OR); blank = no search
     * @param choices selected value per field label (Enum, entity, Boolean); null = any
     * @param mins    minimum text per ranged field label; blank = none
     * @param maxs    maximum text per ranged field label; blank = none
     * @throws IllegalArgumentException for a range value that is not a number
     */
    static <T> Query build(Class<T> type, List<FieldSpec<T>> specs, String text, Map<String, Object> choices,
                           Map<String, String> mins, Map<String, String> maxs) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> params = new LinkedHashMap<>();
        addSearch(type, specs, text, conditions, params);
        for (FieldSpec<T> spec : specs) {
            if (choosable(spec)) {
                addChoice(type, spec, choices.get(spec.label), conditions, params);
            }
            if (spec.ranged) {
                addRange(type, spec, mins.get(spec.label), ">=", "min", conditions, params);
                addRange(type, spec, maxs.get(spec.label), "<=", "max", conditions, params);
            }
        }
        String condition = conditions.isEmpty() ? "1 = 1" : String.join(" and ", conditions);
        return new Query(condition, params);
    }

    private static <T> void addSearch(Class<T> type, List<FieldSpec<T>> specs, String text, List<String> conditions,
                                      Map<String, Object> params) {
        if (text == null || text.isBlank()) {
            return;
        }
        List<String> any = specs.stream().filter(TableFilter::searchable)
                .map(spec -> "lower(e." + spec.property(type) + ") like :search escape '" + ESCAPE + "'").toList();
        if (any.isEmpty()) {
            return;
        }
        conditions.add("(" + String.join(" or ", any) + ")");
        params.put("search", "%" + escape(text.trim().toLowerCase()) + "%");
    }

    private static <T> void addChoice(Class<T> type, FieldSpec<T> spec, Object value, List<String> conditions,
                                      Map<String, Object> params) {
        if (value == null) {
            return;
        }
        String name = "p" + params.size();
        if (spec.kind == Kind.ENTITY) {
            conditions.add("e." + spec.property(type) + ".id = :" + name);
            params.put(name, Entities.id(value));
        } else {
            conditions.add("e." + spec.property(type) + " = :" + name);
            params.put(name, value);
        }
    }

    private static <T> void addRange(Class<T> type, FieldSpec<T> spec, String raw, String operator, String side,
                                     List<String> conditions, Map<String, Object> params) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        double value;
        try {
            value = Double.parseDouble(raw.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(spec.label + " (" + side + "): must be a number");
        }
        String name = "p" + params.size();
        conditions.add("e." + spec.property(type) + " " + operator + " :" + name);
        params.put(name, value);
    }

    private static String escape(String text) {
        return text.replace("" + ESCAPE, ESCAPE + "" + ESCAPE)
                .replace("%", ESCAPE + "%").replace("_", ESCAPE + "_");
    }
}
