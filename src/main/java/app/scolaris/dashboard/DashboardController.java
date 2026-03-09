package app.scolaris.dashboard;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * Controller for the main dashboard screen.
 * Displays KPI cards and a per-class averages table.
 */
public class DashboardController {

    @FXML private Label lblEnrollment;
    @FXML private Label lblCollectionRate;
    @FXML private Label lblOverdue;
    @FXML private Label lblMissingGrades;

    @FXML private TableView<DashboardService.ClasseSummary> classTable;
    @FXML private TableColumn<DashboardService.ClasseSummary, String> colClasseNom;
    @FXML private TableColumn<DashboardService.ClasseSummary, Number> colStudentCount;
    @FXML private TableColumn<DashboardService.ClasseSummary, String> colAvgGrade;

    private final DashboardService dashboardService = new DashboardService();

    @FXML
    private void initialize() {
        setupColumns();
        refresh();
    }

    private void setupColumns() {
        colClasseNom.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getClasseNom()));

        colStudentCount.setCellValueFactory(cd ->
                new SimpleIntegerProperty(cd.getValue().getStudentCount()));

        colAvgGrade.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getAvgGrade().toPlainString() + " / 20"));

        // Color-code averages
        colAvgGrade.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    try {
                        BigDecimal avg = new BigDecimal(item.split(" ")[0]);
                        if (avg.compareTo(BigDecimal.TEN) >= 0) {
                            setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
                        } else {
                            setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
                        }
                    } catch (NumberFormatException e) {
                        setStyle("");
                    }
                }
            }
        });

        // Navigate to grade entry on row click
        classTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                DashboardService.ClasseSummary selected = classTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    navigateTo("/fxml/grade-entry.fxml");
                }
            }
        });
    }

    private void refresh() {
        // KPI 1: Enrollment
        int enrollment = dashboardService.getActiveEnrollmentCount();
        lblEnrollment.setText(String.valueOf(enrollment));

        // KPI 2: Collection rate
        BigDecimal rate = dashboardService.getCollectionRate();
        lblCollectionRate.setText(rate.toPlainString() + " %");

        // KPI 3: Overdue count
        int overdue = dashboardService.getOverduePaymentCount();
        lblOverdue.setText(String.valueOf(overdue));

        // KPI 4: Missing grades
        int missing = dashboardService.getMissingGradesCount();
        lblMissingGrades.setText(String.valueOf(missing));

        // Class averages table
        List<DashboardService.ClasseSummary> summaries = dashboardService.getClassAverages();
        classTable.setItems(FXCollections.observableArrayList(summaries));
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        refresh();
    }

    @FXML
    private void handleOverdueClick(MouseEvent event) {
        navigateTo("/fxml/payment-overview.fxml");
    }

    private void navigateTo(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            StackPane contentPane = (StackPane) lblEnrollment.getScene().lookup("#contentPane");
            if (contentPane != null) {
                contentPane.getChildren().setAll(view);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
