package app.scolaris.auth.ui;

import app.scolaris.auth.model.Utilisateur;
import app.scolaris.auth.service.AuthService;
import app.scolaris.auth.service.SessionContext;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;

import java.io.IOException;
import java.util.Optional;

public class LoginController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    private final AuthService authService = new AuthService();

    @FXML
    private void handleLogin(ActionEvent event) {
        errorLabel.setText("");
        String email = emailField.getText();
        String password = passwordField.getText();
        Optional<Utilisateur> userOpt = authService.login(email, password);
        if (userOpt.isPresent()) {
            SessionContext.setCurrentUser(userOpt.get());
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main-layout.fxml"));
                Parent root = loader.load();
                Scene scene = new Scene(root);
                scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
                Stage stage = (Stage) emailField.getScene().getWindow();
                stage.setTitle("Scolaris");
                stage.setScene(scene);
            } catch (IOException e) {
                errorLabel.setText("Erreur lors du chargement de l'application.");
            }
        } else {
            errorLabel.setText("Email ou mot de passe incorrect.");
        }
    }
}