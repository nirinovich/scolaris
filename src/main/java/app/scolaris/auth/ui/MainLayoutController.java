package app.scolaris.auth.ui;

import app.scolaris.auth.model.Utilisateur;
import app.scolaris.auth.service.SessionContext;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class MainLayoutController {
    @FXML private Button adminButton;
    @FXML private Button paymentsButton;
    @FXML private Button paymentOverviewButton;
    @FXML private Button dashboardButton;
    @FXML private Button academicButton;
    @FXML private StackPane contentPane;

    @FXML
    public void initialize() {
        Utilisateur user = SessionContext.getCurrentUser();
        if (user != null && user.getRole() == Utilisateur.Role.ENSEIGNANT) {
            adminButton.setVisible(false);
            adminButton.setManaged(false);
            paymentsButton.setVisible(false);
            paymentsButton.setManaged(false);
            paymentOverviewButton.setVisible(false);
            paymentOverviewButton.setManaged(false);
            dashboardButton.setVisible(false);
            dashboardButton.setManaged(false);
            academicButton.setVisible(false);
            academicButton.setManaged(false);
        }
        // Load student list by default
        loadView("/fxml/student-list.fxml");
    }

    @FXML
    private void handleStudents(ActionEvent event) {
        loadView("/fxml/student-list.fxml");
    }

    @FXML
    private void handleAcademicYear(ActionEvent event) {
        loadView("/fxml/academic-year.fxml");
    }

    @FXML
    private void handleGrades(ActionEvent event) {
        loadView("/fxml/grade-entry.fxml");
    }

    @FXML
    private void handleBulletins(ActionEvent event) {
        loadView("/fxml/bulletin-preview.fxml");
    }

    @FXML
    private void handlePayments(ActionEvent event) {
        loadView("/fxml/payment-plan.fxml");
    }

    @FXML
    private void handlePaymentOverview(ActionEvent event) {
        loadView("/fxml/payment-overview.fxml");
    }

    @FXML
    private void handleDashboard(ActionEvent event) {
        loadView("/fxml/dashboard.fxml");
    }

    @FXML
    private void handleAdmin(ActionEvent event) {
        loadView("/fxml/user-management.fxml");
    }

    private void loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            contentPane.getChildren().setAll(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}