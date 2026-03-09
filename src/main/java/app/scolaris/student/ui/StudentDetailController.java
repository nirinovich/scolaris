package app.scolaris.student.ui;

import app.scolaris.academic.model.AnneeScolaire;
import app.scolaris.academic.model.Classe;
import app.scolaris.academic.service.AcademicService;
import app.scolaris.payment.model.Echeance;
import app.scolaris.payment.model.PlanScolarite;
import app.scolaris.payment.service.PaymentService;
import app.scolaris.student.model.Eleve;
import app.scolaris.student.model.Inscription;
import app.scolaris.student.service.StudentService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class StudentDetailController {

    @FXML private Label studentName;
    @FXML private Label lblNom;
    @FXML private Label lblPrenom;
    @FXML private Label lblDateNaissance;
    @FXML private Label lblGenre;
    @FXML private Label lblStatut;
    @FXML private Label lblTuteur;
    @FXML private Label lblClasse;

    // Payments tab
    @FXML private Label paymentPlanLabel;
    @FXML private TableView<Echeance> paymentTable;
    @FXML private TableColumn<Echeance, String> payDateColumn;
    @FXML private TableColumn<Echeance, String> payMontantColumn;
    @FXML private TableColumn<Echeance, String> payPayeColumn;
    @FXML private TableColumn<Echeance, String> paySoldeColumn;
    @FXML private TableColumn<Echeance, String> payStatutColumn;
    @FXML private Label paymentBalanceLabel;

    private final StudentService studentService = new StudentService();
    private final AcademicService academicService = new AcademicService();
    private final PaymentService paymentService = new PaymentService();

    private static final NumberFormat CURRENCY = NumberFormat.getNumberInstance(Locale.FRANCE);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private Eleve eleve;

    public void setEleve(Eleve eleve) {
        this.eleve = eleve;
        displayStudent();
    }

    @FXML
    private void initialize() {
        setupPaymentColumns();
    }

    private void setupPaymentColumns() {
        payDateColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getDateEcheance() != null
                        ? cd.getValue().getDateEcheance().format(DATE_FMT) : ""));
        payMontantColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(CURRENCY.format(cd.getValue().getMontant()) + " DA"));
        payPayeColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(CURRENCY.format(cd.getValue().getMontantPaye()) + " DA"));
        paySoldeColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(CURRENCY.format(cd.getValue().getSolde()) + " DA"));
        payStatutColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatut().name()));

        payStatutColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    switch (item) {
                        case "PAYE" -> setStyle("-fx-text-fill: #2e7d32; -fx-font-weight: bold;");
                        case "EN_RETARD" -> setStyle("-fx-text-fill: #c62828; -fx-font-weight: bold;");
                        case "PARTIEL" -> setStyle("-fx-text-fill: #ef6c00; -fx-font-weight: bold;");
                        default -> setStyle("-fx-text-fill: #555;");
                    }
                }
            }
        });
    }

    private void displayStudent() {
        if (eleve == null) return;
        studentName.setText(eleve.getPrenom() + " " + eleve.getNom());
        lblNom.setText(eleve.getNom());
        lblPrenom.setText(eleve.getPrenom());
        lblDateNaissance.setText(eleve.getDateNaissance() != null ? eleve.getDateNaissance().toString() : "");
        lblGenre.setText(eleve.getGenre().name());
        lblStatut.setText(eleve.getStatut().name());
        lblTuteur.setText(eleve.getTuteurNom() + " — " + eleve.getTuteurContact());

        // Find active inscription
        Optional<AnneeScolaire> activeAnnee = academicService.findActiveAnneeScolaire();
        if (activeAnnee.isPresent()) {
            Optional<Inscription> inscription = studentService.findActiveInscription(eleve.getId(), activeAnnee.get().getId());
            lblClasse.setText(inscription.map(Inscription::getClasseLibelle).orElse("Non inscrit"));

            // Load payment data
            inscription.ifPresent(insc -> loadPaymentData(insc.getId()));
        } else {
            lblClasse.setText("Aucune année active");
            paymentPlanLabel.setText("Aucune année scolaire active.");
        }
    }

    private void loadPaymentData(int inscriptionId) {
        Optional<PlanScolarite> planOpt = paymentService.findPlanByInscription(inscriptionId);
        if (planOpt.isEmpty()) {
            paymentPlanLabel.setText("Aucun plan de scolarité enregistré.");
            paymentTable.setItems(FXCollections.emptyObservableList());
            paymentBalanceLabel.setText("");
            return;
        }

        PlanScolarite plan = planOpt.get();
        String statusInfo = plan.getStatut() == PlanScolarite.Statut.EXONERE
                ? " — Exonéré (" + plan.getNoteExoneration() + ")"
                : "";
        paymentPlanLabel.setText("Plan : " + CURRENCY.format(plan.getMontantTotal()) + " DA" + statusInfo);

        List<Echeance> echeances = paymentService.findEcheancesByPlan(plan.getId());
        paymentTable.setItems(FXCollections.observableArrayList(echeances));

        BigDecimal balance = paymentService.getBalance(plan.getId());
        String balanceText = balance.compareTo(BigDecimal.ZERO) == 0
                ? "Solde : 0 DA — Tout est payé ✓"
                : "Solde restant : " + CURRENCY.format(balance) + " DA";
        paymentBalanceLabel.setText(balanceText);
    }

    @FXML
    private void handleBack(ActionEvent event) {
        navigateTo("/fxml/student-list.fxml");
    }

    @FXML
    private void handleEdit(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/student-form.fxml"));
            Parent view = loader.load();
            StudentFormController controller = loader.getController();
            controller.setEleve(eleve);
            StackPane contentPane = (StackPane) studentName.getScene().lookup("#contentPane");
            if (contentPane != null) {
                contentPane.getChildren().setAll(view);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleArchive(ActionEvent event) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Êtes-vous sûr de vouloir archiver cet élève ?", ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirmer l'archivage");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                studentService.archiveStudent(eleve.getId());
                eleve.setStatut(Eleve.Statut.ARCHIVE);
                displayStudent();
            }
        });
    }

    @FXML
    private void handleTransfer(ActionEvent event) {
        Optional<AnneeScolaire> activeAnnee = academicService.findActiveAnneeScolaire();
        if (activeAnnee.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Aucune année scolaire active.").showAndWait();
            return;
        }

        List<Classe> classes = academicService.findClassesByAnnee(activeAnnee.get().getId());
        ChoiceDialog<Classe> dialog = new ChoiceDialog<>(null, classes);
        dialog.setTitle("Transférer l'élève");
        dialog.setHeaderText("Choisir la nouvelle classe");
        dialog.setContentText("Classe:");
        dialog.showAndWait().ifPresent(newClasse -> {
            studentService.transferClass(eleve.getId(), newClasse.getId(), activeAnnee.get().getId());
            displayStudent();
        });
    }

    private void navigateTo(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            StackPane contentPane = (StackPane) studentName.getScene().lookup("#contentPane");
            if (contentPane != null) {
                contentPane.getChildren().setAll(view);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
