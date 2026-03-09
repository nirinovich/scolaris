package app.scolaris.payment.ui;

import app.scolaris.academic.model.Classe;
import app.scolaris.academic.service.AcademicService;
import app.scolaris.payment.model.Echeance;
import app.scolaris.payment.model.PlanScolarite;
import app.scolaris.payment.model.Versement;
import app.scolaris.payment.service.PaymentService;
import app.scolaris.report.BulletinReportService;
import app.scolaris.student.model.Eleve;
import app.scolaris.student.model.Inscription;
import app.scolaris.student.service.StudentService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TuitionPlanController {

    @FXML private ComboBox<Classe> classeCombo;
    @FXML private ComboBox<EleveItem> eleveCombo;
    @FXML private VBox planPane;
    @FXML private Label planInfoLabel;
    @FXML private VBox newPlanPane;
    @FXML private TextField montantField;
    @FXML private Spinner<Integer> nbEcheancesSpinner;
    @FXML private CheckBox exonereCheckbox;
    @FXML private TextField noteExonerationField;
    @FXML private VBox echeancesPane;
    @FXML private TableView<Echeance> echeancesTable;
    @FXML private TableColumn<Echeance, String> echDateColumn;
    @FXML private TableColumn<Echeance, String> echMontantColumn;
    @FXML private TableColumn<Echeance, String> echPayeColumn;
    @FXML private TableColumn<Echeance, String> echSoldeColumn;
    @FXML private TableColumn<Echeance, String> echStatutColumn;
    @FXML private Label balanceLabel;
    @FXML private Label statusLabel;

    private final AcademicService academicService = new AcademicService();
    private final StudentService studentService = new StudentService();
    private final PaymentService paymentService = new PaymentService();

    private Inscription currentInscription;
    private PlanScolarite currentPlan;

    @FXML
    public void initialize() {
        // Load classes
        academicService.findActiveAnneeScolaire().ifPresent(annee ->
                classeCombo.setItems(FXCollections.observableArrayList(
                        academicService.findClassesByAnnee(annee.getId()))));

        classeCombo.setOnAction(e -> loadStudents());

        // Spinner 1-12 instalments
        nbEcheancesSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 12, 3));

        // Waiver toggle
        exonereCheckbox.setOnAction(e -> {
            boolean show = exonereCheckbox.isSelected();
            noteExonerationField.setVisible(show);
            noteExonerationField.setManaged(show);
        });

        // Echeances table columns
        echDateColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getDateEcheance().toString()));
        echMontantColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getMontant().toPlainString()));
        echPayeColumn.setCellValueFactory(cd -> {
            BigDecimal paid = cd.getValue().getMontantPaye();
            return new SimpleStringProperty(paid != null ? paid.toPlainString() : "0");
        });
        echSoldeColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getSolde().toPlainString()));
        echStatutColumn.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatut().name()));

        // Color-code status column
        echStatutColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    switch (item) {
                        case "PAYE" -> setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
                        case "EN_RETARD" -> setStyle("-fx-text-fill: #c00; -fx-font-weight: bold;");
                        case "PARTIEL" -> setStyle("-fx-text-fill: #e67e00; -fx-font-weight: bold;");
                        default -> setStyle("-fx-text-fill: #666;");
                    }
                }
            }
        });
    }

    private void loadStudents() {
        Classe classe = classeCombo.getValue();
        if (classe == null) return;
        List<Eleve> eleves = studentService.search(null, classe.getId(), Eleve.Statut.ACTIF);
        eleveCombo.setItems(FXCollections.observableArrayList(
                eleves.stream().map(el -> new EleveItem(el.getId(), el.getNom() + " " + el.getPrenom())).toList()));
    }

    @FXML
    private void handleLoad(ActionEvent event) {
        Classe classe = classeCombo.getValue();
        EleveItem eleve = eleveCombo.getValue();
        if (classe == null || eleve == null) {
            statusLabel.setText("Sélectionnez une classe et un élève.");
            return;
        }

        // Find active inscription
        Optional<Inscription> inscription = academicService.findActiveAnneeScolaire()
                .flatMap(a -> studentService.findActiveInscription(eleve.id, a.getId()));

        if (inscription.isEmpty()) {
            statusLabel.setText("Cet élève n'a pas d'inscription active.");
            planPane.setVisible(false);
            planPane.setManaged(false);
            return;
        }

        currentInscription = inscription.get();
        planPane.setVisible(true);
        planPane.setManaged(true);

        // Check if a plan already exists
        Optional<PlanScolarite> existingPlan = paymentService.findPlanByInscription(currentInscription.getId());
        if (existingPlan.isPresent()) {
            currentPlan = existingPlan.get();
            showExistingPlan();
        } else {
            currentPlan = null;
            showNewPlanForm(eleve.nom);
        }

        statusLabel.setText("");
    }

    private void showNewPlanForm(String eleveNom) {
        planInfoLabel.setText("Nouveau plan pour : " + eleveNom);
        newPlanPane.setVisible(true);
        newPlanPane.setManaged(true);
        echeancesPane.setVisible(false);
        echeancesPane.setManaged(false);
    }

    private void showExistingPlan() {
        planInfoLabel.setText("Plan existant — " + currentPlan.getMontantTotal().toPlainString() +
                " (" + currentPlan.getStatut() + ")");
        newPlanPane.setVisible(false);
        newPlanPane.setManaged(false);
        echeancesPane.setVisible(true);
        echeancesPane.setManaged(true);

        refreshEcheances();
    }

    private void refreshEcheances() {
        if (currentPlan == null) return;

        paymentService.refreshOverdueStatuses();
        List<Echeance> echeances = paymentService.findEcheancesByPlan(currentPlan.getId());
        echeancesTable.setItems(FXCollections.observableArrayList(echeances));

        BigDecimal balance = paymentService.getBalance(currentPlan.getId());
        balanceLabel.setText("Solde restant : " + balance.toPlainString());
    }

    @FXML
    private void handleCreatePlan(ActionEvent event) {
        if (currentInscription == null) return;

        String montantStr = montantField.getText().trim();
        if (montantStr.isEmpty()) {
            statusLabel.setText("Veuillez entrer le montant total.");
            return;
        }

        BigDecimal montantTotal;
        try {
            montantTotal = new BigDecimal(montantStr);
            if (montantTotal.compareTo(BigDecimal.ZERO) <= 0) {
                statusLabel.setText("Le montant doit être positif.");
                return;
            }
        } catch (NumberFormatException e) {
            statusLabel.setText("Montant invalide.");
            return;
        }

        boolean exonere = exonereCheckbox.isSelected();
        if (exonere && noteExonerationField.getText().trim().isEmpty()) {
            statusLabel.setText("La note d'exonération est obligatoire.");
            return;
        }

        int nbEcheances = nbEcheancesSpinner.getValue();

        // Create plan
        PlanScolarite plan = new PlanScolarite();
        plan.setInscriptionId(currentInscription.getId());
        plan.setMontantTotal(montantTotal);
        plan.setStatut(exonere ? PlanScolarite.Statut.EXONERE : PlanScolarite.Statut.ACTIF);
        plan.setNoteExoneration(exonere ? noteExonerationField.getText().trim() : null);

        // Create echeances with evenly split amounts
        List<Echeance> echeances = new ArrayList<>();
        BigDecimal perInstalment = montantTotal.divide(BigDecimal.valueOf(nbEcheances), 0, java.math.RoundingMode.FLOOR);
        BigDecimal remainder = montantTotal.subtract(perInstalment.multiply(BigDecimal.valueOf(nbEcheances)));

        for (int i = 0; i < nbEcheances; i++) {
            Echeance e = new Echeance();
            BigDecimal amount = perInstalment;
            if (i == nbEcheances - 1) {
                amount = amount.add(remainder); // Add remainder to last instalment
            }
            e.setMontant(amount);
            e.setDateEcheance(LocalDate.now().plusMonths(i + 1));
            e.setStatut(Echeance.Statut.EN_ATTENTE);
            echeances.add(e);
        }

        try {
            currentPlan = paymentService.createPlan(plan, echeances);
            statusLabel.setText("Plan créé avec " + nbEcheances + " échéance(s).");
            showExistingPlan();
        } catch (Exception e) {
            statusLabel.setText("Erreur : " + e.getMessage());
        }
    }

    @FXML
    private void handleAddPayment(ActionEvent event) {
        Echeance selected = echeancesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Sélectionnez une échéance.");
            return;
        }

        if (selected.getStatut() == Echeance.Statut.PAYE) {
            statusLabel.setText("Cette échéance est déjà soldée.");
            return;
        }

        // Show payment dialog
        Dialog<Versement> dialog = createPaymentDialog(selected);
        dialog.showAndWait().ifPresent(versement -> {
            try {
                paymentService.addVersement(versement);
                statusLabel.setText("Versement de " + versement.getMontant().toPlainString() + " enregistré.");
                refreshEcheances();
            } catch (Exception e) {
                statusLabel.setText("Erreur : " + e.getMessage());
            }
        });
    }

    private Dialog<Versement> createPaymentDialog(Echeance echeance) {
        Dialog<Versement> dialog = new Dialog<>();
        dialog.setTitle("Enregistrer un versement");
        dialog.setHeaderText("Échéance du " + echeance.getDateEcheance() +
                " — Solde restant : " + echeance.getSolde().toPlainString());

        ButtonType saveButtonType = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField amountField = new TextField();
        amountField.setPromptText("Montant");

        DatePicker datePicker = new DatePicker(LocalDate.now());

        ComboBox<Versement.MethodePaiement> methodeCombo = new ComboBox<>(
                FXCollections.observableArrayList(Versement.MethodePaiement.values()));
        methodeCombo.setValue(Versement.MethodePaiement.ESPECES);

        grid.add(new Label("Montant :"), 0, 0);
        grid.add(amountField, 1, 0);
        grid.add(new Label("Date :"), 0, 1);
        grid.add(datePicker, 1, 1);
        grid.add(new Label("Méthode :"), 0, 2);
        grid.add(methodeCombo, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    BigDecimal amount = new BigDecimal(amountField.getText().trim());
                    if (amount.compareTo(BigDecimal.ZERO) <= 0) return null;
                    if (amount.compareTo(echeance.getSolde()) > 0) return null;

                    Versement v = new Versement();
                    v.setEcheanceId(echeance.getId());
                    v.setMontant(amount);
                    v.setDateVersement(datePicker.getValue());
                    v.setMethodePaiement(methodeCombo.getValue());
                    return v;
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return null;
        });

        return dialog;
    }

    // ── PDF Export ──

    @FXML
    private void handleExportPaymentPdf(ActionEvent event) {
        if (currentPlan == null) {
            statusLabel.setText("Aucun plan de scolarité sélectionné.");
            return;
        }

        List<Echeance> echeances = paymentService.findEcheancesByPlan(currentPlan.getId());
        EleveItem selectedEleve = eleveCombo.getValue();
        Classe selectedClasse = classeCombo.getValue();

        String eleveNom = selectedEleve != null ? selectedEleve.nom : "—";
        String classeNom = selectedClasse != null ? selectedClasse.toString() : "—";

        BulletinReportService reportService = new BulletinReportService();
        byte[] pdf = reportService.generatePaymentSummary(currentPlan, echeances, eleveNom, classeNom);

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Exporter le relevé de scolarité");
        fileChooser.setInitialFileName("releve_scolarite_" + eleveNom.replace(" ", "_") + ".pdf");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF", "*.pdf"));

        File file = fileChooser.showSaveDialog(classeCombo.getScene().getWindow());
        if (file != null) {
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(file)) {
                fos.write(pdf);
                statusLabel.setText("Relevé exporté avec succès : " + file.getName());
            } catch (Exception e) {
                statusLabel.setText("Erreur lors de l'export : " + e.getMessage());
            }
        }
    }

    // ── Helper types ──

    public static class EleveItem {
        final int id;
        final String nom;

        public EleveItem(int id, String nom) {
            this.id = id;
            this.nom = nom;
        }

        @Override
        public String toString() { return nom; }
    }
}
