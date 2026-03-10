package app.scolaris;

import app.scolaris.infra.db.FlywayMigrator;
import atlantafx.base.theme.PrimerLight;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        // Thème AtlantaFX (dernière version) — appliqué à toute l'application
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        // Run Flyway migrations
        FlywayMigrator.migrate();

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
        Parent root = loader.load();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(App.class.getResource("/css/app.css").toExternalForm());
        stage.setTitle("Scolaris - Connexion");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}