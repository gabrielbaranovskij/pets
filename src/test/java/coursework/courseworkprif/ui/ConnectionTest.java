package coursework.courseworkprif.ui;

import coursework.courseworkprif.fxcontrollers.MainForm;
import coursework.courseworkprif.hibernate.CustomHibernate;
import coursework.courseworkprif.hibernate.DatabaseConnection;
import coursework.courseworkprif.hibernate.GenericHibernate;
import coursework.courseworkprif.model.Administrator;
import coursework.courseworkprif.model.Pet;
import coursework.courseworkprif.model.User;
import coursework.courseworkprif.HelloApplication;
import jakarta.persistence.Persistence;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TabPane;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.File;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionTest {

    private static final String URL = "jdbc:h2:mem:conn;DB_CLOSE_DELAY=-1";

    private static DatabaseConnection newConnection() {
        return new DatabaseConnection(() -> Persistence.createEntityManagerFactory("PetCareTest", Map.of(
                "jakarta.persistence.jdbc.url", URL, "hibernate.hbm2ddl.auto", "update")));
    }

    @BeforeAll
    static void toolkit() {
        boolean started;
        try {
            Platform.startup(() -> { });
            started = true;
        } catch (IllegalStateException alreadyRunning) {
            started = true;
        } catch (Throwable noDisplay) {
            started = false;
        }
        Assumptions.assumeTrue(started, "JavaFX toolkit not available (no display)");
        Platform.setImplicitExit(false);
    }

    @Test
    void connectDisconnectReconnectCycle() {
        DatabaseConnection connection = newConnection();
        CustomHibernate db = connection.db();
        assertFalse(connection.isConnected());
        IllegalStateException before = assertThrows(IllegalStateException.class, () -> db.findAll(Pet.class));
        assertEquals(GenericHibernate.NOT_CONNECTED, before.getMessage());

        connection.connect();
        assertTrue(connection.isConnected());
        assertEquals(URL, connection.url());
        Administrator admin = new Administrator();
        admin.setUsername("cycle-admin");
        db.create(admin);
        int stored = db.findAll(Administrator.class).size();
        assertTrue(stored >= 1);

        connection.disconnect();
        assertFalse(connection.isConnected());
        assertEquals("", connection.url());
        for (Runnable operation : new Runnable[]{
                () -> db.findAll(Administrator.class),
                () -> db.create(new Administrator()),
                () -> db.findWhereFetching(Administrator.class, "1 = 1", Map.of(), java.util.List.of()),
                () -> db.delete(Administrator.class, admin.getId()),
                () -> db.update(admin)}) {
            assertEquals(GenericHibernate.NOT_CONNECTED,
                    assertThrows(IllegalStateException.class, operation::run).getMessage());
        }
        connection.disconnect();

        connection.connect();
        assertTrue(connection.isConnected());
        assertEquals(stored, db.findAll(Administrator.class).size(), "data survives the reconnect");
        connection.disconnect();
    }

    @Test
    void failedConnectStaysDisconnected() {
        DatabaseConnection connection = new DatabaseConnection(() -> {
            throw new IllegalArgumentException("wrapper", new RuntimeException("Communications link failure"));
        });
        IllegalStateException failure = assertThrows(IllegalStateException.class, connection::connect);
        assertEquals("Communications link failure", failure.getMessage());
        assertFalse(connection.isConnected());
        assertThrows(IllegalStateException.class, () -> connection.db().findAll(User.class));
    }

    @Test
    void mainFormMenuAndStatusFollowTheConnection() throws Exception {
        DatabaseConnection connection = newConnection();
        connection.connect();
        Administrator admin = new Administrator();
        admin.setUsername("menu-admin");
        connection.db().create(admin);
        HelloApplication.connection = connection;

        File dir = new File("target/screens");
        assertTrue(dir.isDirectory() || dir.mkdirs());
        fx(() -> {
            FXMLLoader loader = new FXMLLoader(HelloApplication.class.getResource("main-form.fxml"));
            Parent root = loader.load();
            MainForm form = loader.getController();
            form.start(admin, connection, null);
            Scene scene = Ui.styled(new Scene(root, 1200, 750));
            assertEquals("Database: connected (" + URL + ")", form.dbStatus.getText());
            assertTrue(form.connectItem.isDisable());
            assertFalse(form.disconnectItem.isDisable());
            assertFalse(form.content.isDisable());

            form.disconnect();
            assertFalse(connection.isConnected());
            assertEquals("Database: disconnected", form.dbStatus.getText());
            assertFalse(form.connectItem.isDisable());
            assertTrue(form.disconnectItem.isDisable());
            assertTrue(form.content.isDisable());
            TabPane outer = (TabPane) form.content.getChildren().get(0);
            assertTrue(outer.getTabs().size() > 0);
            ImageIO.write(SwingFXUtils.fromFXImage(scene.snapshot(null), null), "png",
                    new File(dir, "disconnected.png"));

            form.connect();
            assertTrue(connection.isConnected());
            assertEquals("Database: connected (" + URL + ")", form.dbStatus.getText());
            assertFalse(form.content.isDisable());
            return null;
        });
        connection.disconnect();
        assertTrue(new File(dir, "disconnected.png").length() > 5_000);
    }

    private static <R> R fx(Callable<R> job) throws Exception {
        CompletableFuture<R> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(job.call());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        try {
            return result.get(60, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof Exception cause) {
                throw cause;
            }
            throw e;
        }
    }
}
