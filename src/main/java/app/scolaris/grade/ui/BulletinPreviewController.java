package app.scolaris.grade.ui;

import app.scolaris.academic.model.Classe;
import app.scolaris.academic.model.Periode;
import app.scolaris.academic.service.AcademicService;
import app.scolaris.grade.model.Bulletin;
import app.scolaris.grade.model.Bulletin.LigneNote;
import app.scolaris.grade.service.GradeService;
import app.scolaris.report.BulletinReportService;
import app.scolaris.student.model.Eleve;
import app.scolaris.student.service.StudentService;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.List;

public class BulletinPreviewController {

    @FXML private ComboBox<Classe> classeCombo;
    @FXML private ComboBox<Periode> periodeCombo;
    @FXML private ComboBox<EleveItem> eleveCombo;
    @FXML private VBox bulletinPane;
    @FXML private Label placeholderLabel;
    @FXML private VBox infoPane;
    @FXML private Label eleveNameLabel;
    @FXML private Label classeLabel;
    @FXML private Label periodeLabel;
    @FXML private GridPane gradesGrid;
    @FXML private HBox summaryPane;
    @FXML private Label moyenneLabel;
    @FXML private Label rangLabel;
    @FXML private Label statusLabel;

    private final AcademicService academicService = new AcademicService();
    private final GradeService gradeService = new GradeService();
    private final StudentService studentService = new StudentService();
    private final BulletinReportService reportService = new BulletinReportService();

    private Bulletin currentBulletin;

    @FXML
    public void initialize() {
        academicService.findActiveAnneeScolaire().ifPresent(annee -> {
            classeCombo.setItems(FXCollections.observableArrayList(
                    academicService.findClassesByAnnee(annee.getId())));
            periodeCombo.setItems(FXCollections.observableArrayList(
                    academicService.findPeriodesByAnnee(annee.getId())));
        });

        classeCombo.setOnAction(e -> loadStudents());
    }

    private void loadStudents() {
        Classe classe = classeCombo.getValue();
        if (classe == null) return;

        // Get students enrolled in this class
        List<Eleve> eleves = studentService.search(null, classe.getId(), Eleve.Statut.ACTIF);
        eleveCombo.setItems(FXCollections.observableArrayList(
                eleves.stream().map(el -> new EleveItem(el.getId(), el.getNom() + " " + el.getPrenom())).toList()));
    }

    @FXML
    private void handlePreview(ActionEvent event) {
        Classe classe = classeCombo.getValue();
        Periode periode = periodeCombo.getValue();
        EleveItem eleve = eleveCombo.getValue();

        if (classe == null || periode == null || eleve == null) {
            statusLabel.setText("Veuillez sélectionner une classe, une période et un élève.");
            return;
        }

        try {
            // Compute all bulletins for rank calculation
            List<Bulletin> all = gradeService.computeAllBulletins(classe.getId(), periode.getId());
            currentBulletin = all.stream()
                    .filter(b -> b.getEleveId() == eleve.id)
                    .findFirst()
                    .orElse(gradeService.computeBulletin(eleve.id, classe.getId(), periode.getId()));

            renderBulletin(currentBulletin);
            statusLabel.setText("");
        } catch (Exception ex) {
            statusLabel.setText("Erreur : " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void renderBulletin(Bulletin bulletin) {
        placeholderLabel.setVisible(false);
        placeholderLabel.setManaged(false);

        // Student info
        infoPane.setVisible(true);
        infoPane.setManaged(true);
        eleveNameLabel.setText(bulletin.getEleveNom() != null ? bulletin.getEleveNom() : "—");
        classeLabel.setText("Classe : " + (bulletin.getClasseLibelle() != null ? bulletin.getClasseLibelle() : "—"));
        periodeLabel.setText("Période : " + (bulletin.getPeriodeLibelle() != null ? bulletin.getPeriodeLibelle() : "—"));

        // Grades grid
        gradesGrid.getChildren().clear();
        gradesGrid.getColumnConstraints().clear();
        gradesGrid.setVisible(true);
        gradesGrid.setManaged(true);

        // Column constraints
        ColumnConstraints col1 = new ColumnConstraints(); col1.setPercentWidth(40); col1.setHgrow(Priority.ALWAYS);
        ColumnConstraints col2 = new ColumnConstraints(); col2.setPercentWidth(15); col2.setHalignment(HPos.CENTER);
        ColumnConstraints col3 = new ColumnConstraints(); col3.setPercentWidth(20); col3.setHalignment(HPos.CENTER);
        ColumnConstraints col4 = new ColumnConstraints(); col4.setPercentWidth(25); col4.setHalignment(HPos.CENTER);
        gradesGrid.getColumnConstraints().addAll(col1, col2, col3, col4);

        // Header row
        addGridHeader(gradesGrid, 0, "Matière");
        addGridHeader(gradesGrid, 1, "Coeff.");
        addGridHeader(gradesGrid, 2, "Note / 20");
        addGridHeader(gradesGrid, 3, "Moy. Classe");

        // Data rows
        int row = 1;
        for (LigneNote ligne : bulletin.getLignes()) {
            boolean alt = row % 2 == 0;
            String bg = alt ? "-fx-background-color: #F0F0FA;" : "-fx-background-color: white;";

            addGridCell(gradesGrid, row, 0, ligne.getMatiereNom(), bg, false);
            addGridCell(gradesGrid, row, 1, String.valueOf(ligne.getCoefficient()), bg, true);
            addGridCell(gradesGrid, row, 2,
                    ligne.getNote() != null ? ligne.getNote().toPlainString() : "—", bg, true);
            addGridCell(gradesGrid, row, 3,
                    ligne.getMoyenneClasse() != null ? ligne.getMoyenneClasse().toPlainString() : "—", bg, true);
            row++;
        }

        // Summary
        summaryPane.setVisible(true);
        summaryPane.setManaged(true);
        moyenneLabel.setText("Moyenne : " +
                (bulletin.getMoyennePonderee() != null ? bulletin.getMoyennePonderee().toPlainString() + " / 20" : "—"));
        rangLabel.setText("Rang : " +
                (bulletin.getRang() > 0 ? bulletin.getRang() + " / " + bulletin.getTotalEleves() : "—"));
    }

    private void addGridHeader(GridPane grid, int col, String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: white; -fx-padding: 6 8;");
        label.setMaxWidth(Double.MAX_VALUE);
        label.setMaxHeight(Double.MAX_VALUE);

        StackPane cell = new StackPane(label);
        cell.setStyle("-fx-background-color: #29417A;");
        GridPane.setHgrow(cell, Priority.ALWAYS);
        grid.add(cell, col, 0);
    }

    private void addGridCell(GridPane grid, int row, int col, String text, String style, boolean center) {
        Label label = new Label(text);
        label.setStyle("-fx-padding: 5 8; " + style);
        if (center) label.setStyle(label.getStyle() + " -fx-alignment: center;");
        label.setMaxWidth(Double.MAX_VALUE);
        label.setMaxHeight(Double.MAX_VALUE);

        StackPane cell = new StackPane(label);
        cell.setStyle(style);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        grid.add(cell, col, row);
    }

    @FXML
    private void handleExportPdf(ActionEvent event) {
        if (currentBulletin == null) {
            statusLabel.setText("Veuillez d'abord afficher un bulletin.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Exporter le bulletin en PDF");
        fileChooser.setInitialFileName("bulletin_" +
                sanitize(currentBulletin.getEleveNom()) + "_" +
                sanitize(currentBulletin.getPeriodeLibelle()) + ".pdf");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("PDF", "*.pdf"));

        File file = fileChooser.showSaveDialog(bulletinPane.getScene().getWindow());
        if (file == null) return;

        try {
            byte[] pdf = reportService.generate(currentBulletin);
            try (FileOutputStream fos = new FileOutputStream(file)) {
                fos.write(pdf);
            }
            statusLabel.setText("PDF exporté : " + file.getName());
        } catch (IOException e) {
            statusLabel.setText("Erreur lors de l'export : " + e.getMessage());
        }
    }

    private String sanitize(String s) {
        if (s == null) return "inconnu";
        return s.replaceAll("[^a-zA-Z0-9àâäéèêëïîôùûüçÀÂÄÉÈÊËÏÎÔÙÛÜÇ]", "_");
    }

    /**
     * Simple wrapper for student items in the ComboBox.
     */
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
