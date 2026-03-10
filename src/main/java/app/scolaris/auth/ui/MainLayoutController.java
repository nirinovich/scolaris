package app.scolaris.auth.ui;

import app.scolaris.auth.model.Utilisateur;
import app.scolaris.auth.service.SessionContext;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignS;
import org.kordamp.ikonli.materialdesign2.MaterialDesignV;

import java.io.IOException;
import java.util.List;

public class MainLayoutController {
    private static final String STUDENT_LIST = "/fxml/student-list.fxml";
    private static final String GRADE_ENTRY = "/fxml/grade-entry.fxml";
    private static final String BULLETIN = "/fxml/bulletin-preview.fxml";
    private static final String PAYMENTS = "/fxml/payment-plan.fxml";
    private static final String PAYMENT_OVERVIEW = "/fxml/payment-overview.fxml";
    private static final String DASHBOARD = "/fxml/dashboard.fxml";
    private static final String ACADEMIC = "/fxml/academic-year.fxml";
    private static final String ADMIN = "/fxml/user-management.fxml";

    @FXML private Button btnStudents;
    @FXML private Button btnGrades;
    @FXML private Button btnBulletins;
    @FXML private Button btnPayments;
    @FXML private Button btnPaymentOverview;
    @FXML private Button btnDashboard;
    @FXML private Button btnAcademic;
    @FXML private Button btnAdmin;
    @FXML private StackPane contentPane;

    private List<Button> navButtons;
    private String currentPath;

    @FXML
    public void initialize() {
        navButtons = List.of(btnStudents, btnGrades, btnBulletins, btnPayments,
                btnPaymentOverview, btnDashboard, btnAcademic, btnAdmin);

        btnStudents.setGraphic(new FontIcon(MaterialDesignA.ACCOUNT_SCHOOL));
        btnGrades.setGraphic(new FontIcon(MaterialDesignC.CLIPBOARD_TEXT));
        btnBulletins.setGraphic(new FontIcon(MaterialDesignC.CLIPBOARD_TEXT_MULTIPLE));
        btnPayments.setGraphic(new FontIcon(MaterialDesignC.CASH_MULTIPLE));
        btnPaymentOverview.setGraphic(new FontIcon(MaterialDesignC.CHART_BOX));
        btnDashboard.setGraphic(new FontIcon(MaterialDesignV.VIEW_DASHBOARD));
        btnAcademic.setGraphic(new FontIcon(MaterialDesignC.CALENDAR));
        btnAdmin.setGraphic(new FontIcon(MaterialDesignA.ACCOUNT_COG));

        Utilisateur user = SessionContext.getCurrentUser();
        if (user != null && user.getRole() == Utilisateur.Role.ENSEIGNANT) {
            btnAdmin.setVisible(false);
            btnAdmin.setManaged(false);
            btnPayments.setVisible(false);
            btnPayments.setManaged(false);
            btnPaymentOverview.setVisible(false);
            btnPaymentOverview.setManaged(false);
            btnDashboard.setVisible(false);
            btnDashboard.setManaged(false);
            btnAcademic.setVisible(false);
            btnAcademic.setManaged(false);
        }

        // Default landing: Dashboard (top priority "Pulse")
        loadView(DASHBOARD);
    }

    @FXML
    private void handleStudents(ActionEvent event) { loadView(STUDENT_LIST); }

    @FXML
    private void handleAcademicYear(ActionEvent event) { loadView(ACADEMIC); }

    @FXML
    private void handleGrades(ActionEvent event) { loadView(GRADE_ENTRY); }

    @FXML
    private void handleBulletins(ActionEvent event) { loadView(BULLETIN); }

    @FXML
    private void handlePayments(ActionEvent event) { loadView(PAYMENTS); }

    @FXML
    private void handlePaymentOverview(ActionEvent event) { loadView(PAYMENT_OVERVIEW); }

    @FXML
    private void handleDashboard(ActionEvent event) { loadView(DASHBOARD); }

    @FXML
    private void handleAdmin(ActionEvent event) { loadView(ADMIN); }

    private void setSelectedNav(Button selected) {
        for (Button btn : navButtons) {
            btn.getStyleClass().remove("selected");
        }
        if (selected != null) {
            selected.getStyleClass().add("selected");
        }
    }

    private void loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            contentPane.getChildren().setAll(view);
            currentPath = fxmlPath;
            Button selected = buttonForPath(fxmlPath);
            setSelectedNav(selected);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private Button buttonForPath(String path) {
        return switch (path) {
            case STUDENT_LIST -> btnStudents;
            case GRADE_ENTRY -> btnGrades;
            case BULLETIN -> btnBulletins;
            case PAYMENTS -> btnPayments;
            case PAYMENT_OVERVIEW -> btnPaymentOverview;
            case DASHBOARD -> btnDashboard;
            case ACADEMIC -> btnAcademic;
            case ADMIN -> btnAdmin;
            default -> null;
        };
    }
}
