package coursework.courseworkprif.ui;

import coursework.courseworkprif.hibernate.CustomHibernate;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** The additional modal window: a form generated from the field specs. Logic lives in FormModel. */
public final class EntityDialog<T> {

    private final CustomHibernate db;
    private final FormModel<T> model;
    private final T entity;
    private final boolean creating;
    private final Map<String, Supplier<Object>> readers = new LinkedHashMap<>();
    private final Label errorLabel = new Label();
    private final Stage stage = new Stage();

    EntityDialog(CustomHibernate db, FormModel<T> model, T entity, boolean creating, String title, Window owner) {
        this.db = db;
        this.model = model;
        this.entity = entity;
        this.creating = creating;
        stage.setTitle(title);
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setScene(Ui.styled(new Scene(buildRoot(), 560, 680)));
    }

    Scene scene() {
        return stage.getScene();
    }

    void showAndWait() {
        stage.showAndWait();
    }

    private VBox buildRoot() {
        ScrollPane scroll = new ScrollPane(buildForm());
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        errorLabel.getStyleClass().add("error-label");
        errorLabel.setWrapText(true);
        errorLabel.managedProperty().bind(errorLabel.textProperty().isNotEmpty());

        Button save = new Button("Save");
        save.setDefaultButton(true);
        save.setOnAction(e -> save());
        Button cancel = new Button("Cancel");
        cancel.setCancelButton(true);
        cancel.setOnAction(e -> stage.close());
        HBox buttons = new HBox(10, save, cancel);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(10, scroll, errorLabel, buttons);
        root.setPadding(new Insets(12));
        return root;
    }

    private GridPane buildForm() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        int row = 0;
        for (FieldSpec<T> spec : model.specs) {
            Label label = new Label(spec.label + (spec.required ? " *" : ""));
            label.setMinWidth(Region.USE_PREF_SIZE);
            GridPane.setValignment(label, VPos.TOP);
            Node widget = widget(spec);
            GridPane.setHgrow(widget, Priority.ALWAYS);
            grid.addRow(row++, label, widget);
        }
        return grid;
    }

    private void save() {
        String problem = model.save(entity, creating, readAll());
        if (problem == null) {
            stage.close();
        } else {
            errorLabel.setText(problem);
        }
    }

    private Map<String, Object> readAll() {
        Map<String, Object> raw = new LinkedHashMap<>();
        readers.forEach((label, reader) -> raw.put(label, reader.get()));
        return raw;
    }

    private Node widget(FieldSpec<T> spec) {
        Object current = spec.getter.apply(entity);
        Supplier<Object> reader;
        Node node;
        switch (spec.kind) {
            case TEXT -> {
                TextField field = new TextField(FieldSpec.show(current));
                reader = field::getText;
                node = field;
            }
            case INT, DOUBLE -> {
                TextField field = new TextField(current == null ? "" : current.toString());
                reader = field::getText;
                node = field;
            }
            case TEXT_AREA -> {
                TextArea area = new TextArea(current == null ? "" : current.toString());
                area.setPrefRowCount(4);
                area.setWrapText(true);
                reader = area::getText;
                node = area;
            }
            case PASSWORD -> {
                PasswordField field = new PasswordField();
                field.setPromptText(creating ? "at least 4 characters" : "leave empty to keep the current password");
                reader = field::getText;
                node = field;
            }
            case BOOL -> {
                CheckBox box = new CheckBox();
                box.setSelected(Boolean.TRUE.equals(current));
                reader = box::isSelected;
                node = box;
            }
            case DATE -> {
                DatePicker picker = datePicker((LocalDate) current);
                reader = () -> picker.getValue() == null ? "" : picker.getValue().toString();
                node = picker;
            }
            case TIME -> {
                TextField field = timeField((LocalTime) current);
                reader = field::getText;
                node = field;
            }
            case DATE_TIME -> {
                LocalDateTime value = (LocalDateTime) current;
                DatePicker picker = datePicker(value == null ? null : value.toLocalDate());
                TextField time = timeField(value == null ? null : value.toLocalTime());
                reader = () -> dateTimeText(picker, time);
                node = new HBox(8, picker, time);
            }
            case FILE -> {
                TextField field = new TextField(FieldSpec.show(current));
                Button browse = new Button("Browse...");
                browse.setOnAction(e -> browseInto(field));
                HBox.setHgrow(field, Priority.ALWAYS);
                reader = field::getText;
                node = new HBox(8, field, browse);
            }
            case ENUM, ENTITY -> {
                ComboBox<Object> combo = comboBox(spec, current);
                reader = combo::getValue;
                node = spec.required ? combo : withClear(combo);
            }
            case ENUM_SET, ENTITY_LIST -> {
                ListView<Object> list = listView(spec, current);
                reader = () -> spec.kind == FieldSpec.Kind.ENUM_SET
                        ? new LinkedHashSet<>(list.getSelectionModel().getSelectedItems())
                        : new ArrayList<>(list.getSelectionModel().getSelectedItems());
                node = list;
            }
            default -> throw new IllegalStateException("Unsupported kind " + spec.kind);
        }
        readers.put(spec.label, reader);
        return node;
    }

    private DatePicker datePicker(LocalDate value) {
        DatePicker picker = new DatePicker(value);
        picker.setPromptText("yyyy-MM-dd");
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : date.toString();
            }

            @Override
            public LocalDate fromString(String text) {
                return text == null || text.isBlank() ? null : LocalDate.parse(text.trim());
            }
        });
        return picker;
    }

    private TextField timeField(LocalTime value) {
        TextField field = new TextField(value == null ? "" : value.format(FormModel.TIME));
        field.setPromptText("HH:mm");
        field.setPrefColumnCount(6);
        return field;
    }

    private String dateTimeText(DatePicker picker, TextField time) {
        String date = picker.getValue() == null ? "" : picker.getValue().toString();
        return (date + " " + time.getText().trim()).trim();
    }

    private void browseInto(TextField target) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose file");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"),
                new FileChooser.ExtensionFilter("All files", "*.*"));
        java.io.File file = chooser.showOpenDialog(stage);
        if (file != null) {
            target.setText(file.getAbsolutePath());
        }
    }

    private Node withClear(ComboBox<Object> combo) {
        Button clear = new Button("Clear");
        clear.setOnAction(e -> combo.setValue(null));
        HBox.setHgrow(combo, Priority.ALWAYS);
        combo.setMaxWidth(Double.MAX_VALUE);
        return new HBox(8, combo, clear);
    }

    private ComboBox<Object> comboBox(FieldSpec<T> spec, Object current) {
        ComboBox<Object> combo = new ComboBox<>();
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setConverter(labels());
        combo.getItems().addAll(items(spec));
        combo.setValue(match(combo.getItems(), current));
        return combo;
    }

    private ListView<Object> listView(FieldSpec<T> spec, Object current) {
        ListView<Object> list = new ListView<>();
        list.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        list.setPrefHeight(110);
        list.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(Object item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : labels().toString(item));
            }
        });
        list.getItems().addAll(items(spec));
        for (Object selected : (java.util.Collection<?>) (current == null ? List.of() : current)) {
            Object item = match(list.getItems(), selected);
            if (item != null) {
                list.getSelectionModel().select(item);
            }
        }
        return list;
    }

    private List<Object> items(FieldSpec<T> spec) {
        List<Object> items = spec.kind == FieldSpec.Kind.ENUM || spec.kind == FieldSpec.Kind.ENUM_SET
                ? List.of(spec.type.getEnumConstants())
                : new ArrayList<Object>(db.findAll(spec.type));
        return items.stream().filter(spec.filter).toList();
    }

    private Object match(List<Object> items, Object current) {
        if (current == null) {
            return null;
        }
        if (current instanceof Enum<?>) {
            return current;
        }
        return items.stream().filter(item -> Entities.sameRow(item, current)).findFirst().orElse(null);
    }

    private StringConverter<Object> labels() {
        return new StringConverter<>() {
            @Override
            public String toString(Object item) {
                return item instanceof Enum<?> ? item.toString() : Entities.label(item);
            }

            @Override
            public Object fromString(String text) {
                return null;
            }
        };
    }
}
