package coursework.courseworkprif.ui;

import coursework.courseworkprif.hibernate.CustomHibernate;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A tab with a table of one entity type, a database-side filter bar and New / Edit / Delete / Refresh.
 * Filters are derived from the field specs: text search over the string columns, one ComboBox per enum,
 * to-one entity and boolean field, and min/max boxes for ranged numbers. Everything runs in the database.
 */
public final class CrudTab<T> extends Tab {

    private static final String ANY = "Any";

    private final CustomHibernate db;
    private final Class<T> type;
    private final Supplier<T> factory;
    private final List<FieldSpec<T>> specs;
    private final Operations<T> operations;
    private final FormModel<T> model;
    private final ObservableList<T> rows = FXCollections.observableArrayList();
    private final TableView<T> table = new TableView<>();
    private final TextField search = new TextField();
    private final Map<String, ComboBox<Object>> choiceBoxes = new LinkedHashMap<>();
    private final Map<String, TextField> minFields = new LinkedHashMap<>();
    private final Map<String, TextField> maxFields = new LinkedHashMap<>();

    public CrudTab(CustomHibernate db, Class<T> type, String title, Supplier<T> factory, List<FieldSpec<T>> specs,
                   Operations<T> operations) {
        super(title);
        this.db = db;
        this.type = type;
        this.factory = factory;
        this.specs = specs;
        this.operations = operations;
        this.model = new FormModel<>(specs, operations);
        setClosable(false);
        setContent(buildContent());
        setOnSelectionChanged(e -> {
            if (isSelected()) {
                refresh();
            }
        });
    }

    public Class<T> entityType() {
        return type;
    }

    T newEntity() {
        return factory.get();
    }

    List<FieldSpec<T>> specs() {
        return specs;
    }

    Operations<T> operations() {
        return operations;
    }

    FormModel<T> model() {
        return model;
    }

    TableView<T> table() {
        return table;
    }

    /** Reloads the rows through the current filter; throws on a database or filter problem. */
    void load() {
        loadEntityChoices();
        TableFilter.Query query = TableFilter.build(type, specs, search.getText(), selectedChoices(),
                texts(minFields), texts(maxFields));
        List<String> attributes = specs.stream().map(s -> s.attribute).filter(a -> a != null).toList();
        rows.setAll(db.findWhereFetching(type, query.condition(), query.params(), attributes));
    }

    /** Reloads the rows and shows a database problem to the user. */
    public void refresh() {
        try {
            load();
        } catch (RuntimeException e) {
            Ui.error(window(), "Cannot load " + getText() + ": " + e.getMessage());
        }
    }

    /** Empties the table (used while disconnected). */
    public void clear() {
        rows.clear();
    }

    void setSearchText(String text) {
        search.setText(text);
    }

    /** Picks a value (enum constant, Boolean or entity row) in the filter of the given field; null = Any. */
    void choose(String label, Object value) {
        ComboBox<Object> box = choiceBoxes.get(label);
        box.setValue(value == null ? ANY : match(box.getItems(), value));
    }

    void setRange(String label, String min, String max) {
        minFields.get(label).setText(min);
        maxFields.get(label).setText(max);
    }

    void clearFilters() {
        search.clear();
        choiceBoxes.values().forEach(box -> box.setValue(ANY));
        minFields.values().forEach(TextField::clear);
        maxFields.values().forEach(TextField::clear);
    }

    EntityDialog<T> dialogFor(T entity, boolean creating) {
        String title = (creating ? "New " : "Edit ") + type.getSimpleName();
        return new EntityDialog<>(db, model, entity, creating, title, window());
    }

    private VBox buildContent() {
        buildColumns();
        table.setPlaceholder(new Label("No rows"));
        SortedList<T> sorted = new SortedList<>(rows);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setRowFactory(view -> {
            TableRow<T> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    edit();
                }
            });
            return row;
        });
        VBox.setVgrow(table, Priority.ALWAYS);

        search.setPromptText("Search text...");
        search.setPrefColumnCount(24);
        search.setOnAction(e -> refresh());
        Button searchButton = button("Search", this::refresh);
        Button clearButton = button("Clear", () -> {
            clearFilters();
            refresh();
        });

        Button create = button("New", this::create);
        Button edit = button("Edit", this::edit);
        Button delete = button("Delete", this::delete);
        Button reload = button("Refresh", this::refresh);
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(8, search, searchButton, clearButton, spacer, create, edit, delete, reload);
        bar.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(8, bar);
        FlowPane filters = buildFilters();
        if (!filters.getChildren().isEmpty()) {
            box.getChildren().add(filters);
        }
        box.getChildren().add(table);
        box.setPadding(new Insets(10));
        return box;
    }

    private FlowPane buildFilters() {
        FlowPane pane = new FlowPane(16, 6);
        for (FieldSpec<T> spec : specs) {
            if (TableFilter.choosable(spec)) {
                ComboBox<Object> box = choiceBox(spec);
                choiceBoxes.put(spec.label, box);
                pane.getChildren().add(labelled(spec.label, box));
            }
            if (spec.ranged) {
                TextField min = rangeField("min");
                TextField max = rangeField("max");
                minFields.put(spec.label, min);
                maxFields.put(spec.label, max);
                pane.getChildren().add(labelled(spec.label, new HBox(4, min, max)));
            }
        }
        return pane;
    }

    private HBox labelled(String text, javafx.scene.Node node) {
        HBox box = new HBox(5, new Label(text), node);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private TextField rangeField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setPrefColumnCount(5);
        field.setOnAction(e -> refresh());
        return field;
    }

    private ComboBox<Object> choiceBox(FieldSpec<T> spec) {
        ComboBox<Object> box = new ComboBox<>();
        box.setConverter(new StringConverter<>() {
            @Override
            public String toString(Object item) {
                if (item instanceof Boolean flag) {
                    return flag ? "Yes" : "No";
                }
                return item instanceof String || item instanceof Enum<?> ? item.toString() : Entities.label(item);
            }

            @Override
            public Object fromString(String text) {
                return null;
            }
        });
        List<Object> items = new ArrayList<>(List.of(ANY));
        if (spec.kind == FieldSpec.Kind.ENUM) {
            items.addAll(List.of(spec.type.getEnumConstants()));
        } else if (spec.kind == FieldSpec.Kind.BOOL) {
            items.addAll(List.of(Boolean.TRUE, Boolean.FALSE));
        }
        box.getItems().setAll(items);
        box.setValue(ANY);
        return box;
    }

    private void loadEntityChoices() {
        for (FieldSpec<T> spec : specs) {
            if (spec.kind != FieldSpec.Kind.ENTITY) {
                continue;
            }
            ComboBox<Object> box = choiceBoxes.get(spec.label);
            Object selected = box.getValue();
            List<Object> items = new ArrayList<>(List.of(ANY));
            db.findAll(spec.type).stream().filter(spec.filter).forEach(items::add);
            box.getItems().setAll(items);
            box.setValue(match(items, selected));
        }
    }

    private Object match(List<Object> items, Object wanted) {
        if (wanted == null || ANY.equals(wanted)) {
            return ANY;
        }
        boolean entityWanted = !(wanted instanceof Enum<?> || wanted instanceof Boolean);
        return items.stream().filter(item -> item.equals(wanted)
                || (entityWanted && !(item instanceof String) && Entities.sameRow(item, wanted))).findFirst().orElse(ANY);
    }

    private Map<String, Object> selectedChoices() {
        Map<String, Object> choices = new HashMap<>();
        choiceBoxes.forEach((label, box) -> choices.put(label, ANY.equals(box.getValue()) ? null : box.getValue()));
        return choices;
    }

    private static Map<String, String> texts(Map<String, TextField> fields) {
        Map<String, String> texts = new HashMap<>();
        fields.forEach((label, field) -> texts.put(label, field.getText()));
        return texts;
    }

    private void buildColumns() {
        TableColumn<T, Number> id = new TableColumn<>("Id");
        id.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(Entities.id(c.getValue())));
        id.setPrefWidth(55);
        table.getColumns().add(id);
        for (FieldSpec<T> spec : specs) {
            if (spec.kind == FieldSpec.Kind.PASSWORD) {
                continue;
            }
            TableColumn<T, String> column = new TableColumn<>(spec.label);
            column.setCellValueFactory(c -> new ReadOnlyStringWrapper(spec.display(c.getValue())));
            column.setPrefWidth(130);
            table.getColumns().add(column);
        }
    }

    private Button button(String text, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(e -> action.run());
        return button;
    }

    private void create() {
        open(factory.get(), true);
    }

    private void edit() {
        T selected = table.getSelectionModel().getSelectedItem();
        if (selected != null) {
            open(selected, false);
        }
    }

    private void open(T entity, boolean creating) {
        try {
            dialogFor(entity, creating).showAndWait();
        } catch (RuntimeException e) {
            Ui.error(window(), e.getMessage());
        }
        refresh();
    }

    private void delete() {
        T selected = table.getSelectionModel().getSelectedItem();
        if (selected == null
                || !Ui.confirm(window(), "Delete " + Entities.label(selected) + "?\nThe parts that belong to it are deleted too.")) {
            return;
        }
        try {
            String note = operations.delete(Entities.id(selected));
            if (note != null) {
                Ui.info(window(), note);
            }
        } catch (RuntimeException e) {
            Ui.error(window(), e.getMessage());
        }
        refresh();
    }

    private Window window() {
        return table.getScene() == null ? null : table.getScene().getWindow();
    }
}
