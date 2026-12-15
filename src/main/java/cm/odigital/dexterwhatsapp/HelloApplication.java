package cm.odigital.dexterwhatsapp;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) {
        Path appData = Path.of(System.getProperty("user.home"), ".dexter-whatsapp");
        DexterController controller = new DexterController(appData);
        Scene scene = new Scene(controller.createView(), 1180, 760);
        scene.getStylesheets().add(HelloApplication.class.getResource("styles.css").toExternalForm());
        stage.setTitle("Dexter — WhatsApp sessions");
        stage.setMinWidth(860);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
        controller.restoreSessions();
    }
}
