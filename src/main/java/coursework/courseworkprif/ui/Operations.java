package coursework.courseworkprif.ui;

import coursework.courseworkprif.hibernate.CustomHibernate;

/** How one entity type is persisted; defaults use the generic CRUD, special rules override single methods. */
public interface Operations<T> {

    T create(T entity);

    T update(T entity);

    /** Deletes the row; returns a note to show the user, or null. */
    String delete(int id);

    static <T> Operations<T> standard(CustomHibernate db, Class<T> type) {
        return new Operations<>() {
            @Override
            public T create(T entity) {
                return db.create(entity);
            }

            @Override
            public T update(T entity) {
                return db.update(entity);
            }

            @Override
            public String delete(int id) {
                db.delete(type, id);
                return null;
            }
        };
    }
}
