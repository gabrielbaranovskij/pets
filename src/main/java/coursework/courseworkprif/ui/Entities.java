package coursework.courseworkprif.ui;

import java.lang.reflect.InvocationTargetException;

/** Reflection helpers for model objects, which all expose a Lombok getId(). */
final class Entities {

    private Entities() {
    }

    static int id(Object entity) {
        try {
            return (int) entity.getClass().getMethod("getId").invoke(entity);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Cannot read id of " + entity.getClass().getSimpleName() + ": " + e, e);
        }
    }

    static boolean sameRow(Object a, Object b) {
        return a != null && b != null && id(a) == id(b);
    }

    static String label(Object entity) {
        return entity == null ? "" : entity + " (#" + id(entity) + ")";
    }
}
