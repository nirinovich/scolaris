package app.scolaris.payment.ui;

import app.scolaris.payment.service.PaymentService;
import app.scolaris.payment.service.PaymentService.PaymentSummary;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.util.List;

public class PaymentOverviewController {

    @FXML private TableView<PaymentSummary> overviewTable;
    @FXML private TableColumn<PaymentSummary, String> eleveColumn;
    @FXML private TableColumn<PaymentSummary, String> classeColumn;
    @FXML private TableColumn<PaymentSummary, String> totalDuColumn;
    @FXML private TableColumn<PaymentSummary, String> totalPayeColumn;
    @FXML private TableColumn<PaymentSummary, String> soldeColumn;
    @FXML private TableColumn<PaymentSummary, String> statutColumn;
    @FXML private Label totalStudentsLabel;
    @FXML private Label totalCollectedLabel;
    @FXML private Label totalOwedLabel;

    private final PaymentService paymentService = new PaymentService();

    @FXML
    public void initialize() {
        eleveColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().eleveNom));
        classeColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().classeLibelle));
        totalDuColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().totalDu.toPlainString()));
        totalPayeColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().totalPaye.toPlainString()));
        soldeColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().solde.toPlainString()));
        statutColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().statusLabel));

        // Color-code status
        statutColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    switch (item) {
                        case "SOLDÉ" -> setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                        case "EN RETARD" -> setStyle("-fx-text-fill: #c00; -fx-font-weight: bold;");
                        case "PARTIEL" -> setStyle("-fx-text-fill: #e67e00; -fx-font-weight: bold;");
                        case "EXONÉRÉ" -> setStyle("-fx-text-fill: #0077cc; -fx-font-weight: bold;");
                        default -> setStyle("-fx-text-fill: #666;");
                    }
                }
            }
        });

        // Color-code solde column (red for outstanding)
        soldeColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    try {
                        BigDecimal val = new BigDecimal(item);
                        if (val.compareTo(BigDecimal.ZERO) > 0) {
                            setStyle("-fx-text-fill: #c00;");
                        } else {
                            setStyle("-fx-text-fill: green;");
                        }
                    } catch (NumberFormatException e) {
                        setStyle("");
                    }
                }
            }
        });

        loadData();
    }

    @FXML
    private void handleRefresh(ActionEvent event) {
        loadData();
    }

    private void loadData() {
        paymentService.refreshOverdueStatuses();
        List<PaymentSummary> data = paymentService.getSchoolOverview();
        overviewTable.setItems(FXCollections.observableArrayList(data));

        // Compute totals
        BigDecimal totalDu = BigDecimal.ZERO;
        BigDecimal totalPaye = BigDecimal.ZERO;
        for (PaymentSummary s : data) {
            totalDu = totalDu.add(s.totalDu);
            totalPaye = totalPaye.add(s.totalPaye);
        }

        totalStudentsLabel.setText("Élèves : " + data.size());
        totalCollectedLabel.setText("Collecté : " + totalPaye.toPlainString());
        totalOwedLabel.setText("Restant : " + totalDu.subtract(totalPaye).toPlainString());
    }
}
