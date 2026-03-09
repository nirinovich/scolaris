package app.scolaris.grade.ui;

import app.scolaris.academic.model.Classe;
import app.scolaris.academic.model.Matiere;
import app.scolaris.academic.model.Periode;
import app.scolaris.academic.service.AcademicService;
import app.scolaris.auth.service.SessionContext;
import app.scolaris.grade.model.Note;
import app.scolaris.grade.service.GradeService;
import app.scolaris.grade.service.GradeService.NoteRow;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.TextFieldTableCell;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class GradeEntryController {

    @FXML private ComboBox<Classe> classeCombo;
    @FXML private ComboBox<Periode> periodeCombo;
    @FXML private ComboBox<Matiere> matiereCombo;
    @FXML private TableView<NoteRow> gradeTable;
    @FXML private TableColumn<NoteRow, String> eleveColumn;
    @FXML private TableColumn<NoteRow, String> noteColumn;
    @FXML private Label statusLabel;

    private final AcademicService academicService = new AcademicService();
    private final GradeService gradeService = new GradeService();
    private final ObservableList<NoteRow> rows = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Load active year's classes
        academicService.findActiveAnneeScolaire().ifPresent(annee -> {
            classeCombo.setItems(FXCollections.observableArrayList(
                    academicService.findClassesByAnnee(annee.getId())));

            periodeCombo.setItems(FXCollections.observableArrayList(
                    academicService.findPeriodesByAnnee(annee.getId())));
        });

        // When class changes, reload subjects
        classeCombo.setOnAction(e -> loadMatieres());

        // Table setup
        eleveColumn.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().eleveNom));

        noteColumn.setCellValueFactory(cd -> {
            BigDecimal val = cd.getValue().valeur;
            return new SimpleStringProperty(val != null ? val.toPlainString() : "");
        });
        noteColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        noteColumn.setOnEditCommit(event -> {
            NoteRow row = event.getRowValue();
            String newVal = event.getNewValue().trim();
            if (newVal.isEmpty()) {
                row.valeur = null;
            } else {
                try {
                    BigDecimal parsed = new BigDecimal(newVal);
                    if (parsed.compareTo(BigDecimal.ZERO) < 0 || parsed.compareTo(new BigDecimal("20")) > 0) {
                        statusLabel.setText("La note doit être entre 0 et 20.");
                        gradeTable.refresh();
                        return;
                    }
                    row.valeur = parsed;
                } catch (NumberFormatException ex) {
                    statusLabel.setText("Valeur invalide : " + newVal);
                    gradeTable.refresh();
                    return;
                }
            }
            statusLabel.setText("");
        });

        gradeTable.setItems(rows);
        gradeTable.setEditable(true);
    }

    private void loadMatieres() {
        Classe selected = classeCombo.getValue();
        if (selected == null) return;
        matiereCombo.setItems(FXCollections.observableArrayList(
                gradeService.findMatieresByClasse(selected.getId())));
    }

    @FXML
    private void handleLoad(ActionEvent event) {
        Classe classe = classeCombo.getValue();
        Periode periode = periodeCombo.getValue();
        Matiere matiere = matiereCombo.getValue();

        if (classe == null || periode == null || matiere == null) {
            statusLabel.setText("Veuillez sélectionner une classe, une période et une matière.");
            return;
        }

        List<NoteRow> loaded = gradeService.getGradeRows(classe.getId(), periode.getId(), matiere.getId());
        rows.setAll(loaded);
        statusLabel.setText(loaded.size() + " élève(s) chargé(s).");
    }

    @FXML
    private void handleSave(ActionEvent event) {
        Classe classe = classeCombo.getValue();
        Periode periode = periodeCombo.getValue();
        Matiere matiere = matiereCombo.getValue();

        if (classe == null || periode == null || matiere == null) {
            statusLabel.setText("Veuillez d'abord charger les données.");
            return;
        }

        int auteurId = SessionContext.getCurrentUser() != null
                ? SessionContext.getCurrentUser().getId() : 0;

        List<Note> toSave = new ArrayList<>();
        for (NoteRow row : rows) {
            if (row.valeur == null) continue; // Skip empty grades

            Note note = new Note();
            if (row.noteId > 0) {
                note.setId(row.noteId);
            }
            note.setInscriptionId(row.inscriptionId);
            note.setMatiereId(matiere.getId());
            note.setPeriodeId(periode.getId());
            note.setValeur(row.valeur);
            note.setAuteurId(auteurId);
            toSave.add(note);
        }

        if (toSave.isEmpty()) {
            statusLabel.setText("Aucune note à enregistrer.");
            return;
        }

        try {
            gradeService.saveAllNotes(toSave);
            statusLabel.setText(toSave.size() + " note(s) enregistrée(s) avec succès.");
            // Reload to refresh note IDs
            handleLoad(event);
        } catch (Exception ex) {
            statusLabel.setText("Erreur : " + ex.getMessage());
        }
    }
}
