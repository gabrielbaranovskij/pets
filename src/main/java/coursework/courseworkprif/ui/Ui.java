package coursework.courseworkprif.ui;

import coursework.courseworkprif.HelloApplication;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/** Popups and shared styling. */
public final class Ui {

    private Ui() {
    }

    public static void error(Window owner, String message) {
        alert(Alert.AlertType.ERROR, "Error", message, owner).showAndWait();
    }

    public static void info(Window owner, String message) {
        alert(Alert.AlertType.INFORMATION, "Information", message, owner).showAndWait();
    }

    public static boolean confirm(Window owner, String message) {
        Alert alert = alert(Alert.AlertType.CONFIRMATION, "Please confirm", message, owner);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    public static Scene styled(Scene scene) {
        scene.getStylesheets().add(HelloApplication.class.getResource("style.css").toExternalForm());
        return scene;
    }

    private static Alert alert(Alert.AlertType type, String title, String message, Window owner) {
        Alert alert = new Alert(type, message);
        alert.setTitle(title);
        alert.setHeaderText(null);
        if (owner != null) {
            alert.initOwner(owner);
        }
        return alert;
    }
}
