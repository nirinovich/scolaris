package app.scolaris.academic.ui;

import app.scolaris.academic.model.AnneeScolaire;
import app.scolaris.academic.model.Classe;
import app.scolaris.academic.model.Matiere;
import app.scolaris.academic.model.Periode;
import app.scolaris.academic.service.AcademicService;
import app.scolaris.grade.service.GradeService;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class AcademicYearController {

    @FXML private ComboBox<AnneeScolaire> anneeCombo;
    @FXML private ComboBox<String> periodeTypeCombo;
    @FXML private ListView<Periode> periodesList;
    @FXML private TextField classeLibelleField;
    @FXML private TextField classeNiveauField;
    @FXML private ListView<Classe> classesList;
    @FXML private Label statusLabel;

    // Subject management fields
    @FXML private ComboBox<Classe> matiereClasseCombo;
    @FXML private TextField matiereNomField;
    @FXML private TextField matiereCoefficientField;
    @FXML private ComboBox<EnseignantItem> enseignantCombo;
    @FXML private ListView<Matiere> matieresList;

    private final AcademicService academicService = new AcademicService();
    private final GradeService gradeService = new GradeService();

    @FXML
    public void initialize() {
        periodeTypeCombo.setItems(FXCollections.observableArrayList("TRIMESTRE", "SEMESTRE"));
        refreshAnnees();
        anneeCombo.setOnAction(e -> refreshDetails());

        // Subject management: load teachers
        loadEnseignants();
        matiereClasseCombo.setOnAction(e -> refreshMatieres());
    }

    private void refreshAnnees() {
        List<AnneeScolaire> annees = academicService.findAllAnneeScolaires();
        anneeCombo.setItems(FXCollections.observableArrayList(annees));
        if (!annees.isEmpty()) {
            // Select active year, or first
            annees.stream().filter(AnneeScolaire::isActive).findFirst()
                    .ifPresentOrElse(anneeCombo::setValue, () -> anneeCombo.setValue(annees.get(0)));
            refreshDetails();
        }
    }

    private void refreshDetails() {
        AnneeScolaire selected = anneeCombo.getValue();
        if (selected == null) return;

        List<Periode> periodes = academicService.findPeriodesByAnnee(selected.getId());
        periodesList.setItems(FXCollections.observableArrayList(periodes));

        List<Classe> classes = academicService.findClassesByAnnee(selected.getId());
        classesList.setItems(FXCollections.observableArrayList(classes));

        // Update class combo for subject management
        matiereClasseCombo.setItems(FXCollections.observableArrayList(classes));
    }

    @FXML
    private void handleNewAnnee(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog("2025-2026");
        dialog.setTitle("Nouvelle année scolaire");
        dialog.setHeaderText("Créer une nouvelle année");
        dialog.setContentText("Libellé (ex: 2025-2026):");
        dialog.showAndWait().ifPresent(libelle -> {
            AnneeScolaire a = new AnneeScolaire();
            a.setLibelle(libelle);
            a.setDateDebut(LocalDate.of(2025, 9, 1));
            a.setDateFin(LocalDate.of(2026, 6, 30));
            academicService.createAnneeScolaire(a);
            statusLabel.setText("Année '" + libelle + "' créée.");
            refreshAnnees();
        });
    }

    @FXML
    private void handleActivate(ActionEvent event) {
        AnneeScolaire selected = anneeCombo.getValue();
        if (selected == null) return;
        academicService.activateAnneeScolaire(selected.getId());
        statusLabel.setText("Année '" + selected.getLibelle() + "' activée.");
        refreshAnnees();
    }

    @FXML
    private void handleGeneratePeriodes(ActionEvent event) {
        AnneeScolaire selected = anneeCombo.getValue();
        String type = periodeTypeCombo.getValue();
        if (selected == null || type == null) {
            statusLabel.setText("Veuillez sélectionner une année et un type.");
            return;
        }

        int count = "TRIMESTRE".equals(type) ? 3 : 2;
        String[] labels = "TRIMESTRE".equals(type)
                ? new String[]{"1er Trimestre", "2ème Trimestre", "3ème Trimestre"}
                : new String[]{"1er Semestre", "2ème Semestre"};

        for (int i = 0; i < count; i++) {
            Periode p = new Periode();
            p.setAnneeScolaireId(selected.getId());
            p.setLibelle(labels[i]);
            p.setType(Periode.Type.valueOf(type));
            p.setOrdre(i + 1);
            academicService.createPeriode(p);
        }
        statusLabel.setText(count + " périodes créées.");
        refreshDetails();
    }

    @FXML
    private void handleAddClasse(ActionEvent event) {
        AnneeScolaire selected = anneeCombo.getValue();
        String libelle = classeLibelleField.getText().trim();
        String niveau = classeNiveauField.getText().trim();

        if (selected == null || libelle.isEmpty() || niveau.isEmpty()) {
            statusLabel.setText("Veuillez remplir tous les champs.");
            return;
        }

        Classe c = new Classe(libelle, niveau);
        c.setAnneeScolaireId(selected.getId());
        academicService.createClasse(c);
        classeLibelleField.clear();
        classeNiveauField.clear();
        statusLabel.setText("Classe '" + libelle + "' ajoutée.");
        refreshDetails();
    }

    @FXML
    private void handleDeleteClasse(ActionEvent event) {
        Classe selected = classesList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Sélectionnez une classe à supprimer.");
            return;
        }
        academicService.deleteClasse(selected.getId());
        statusLabel.setText("Classe supprimée.");
        refreshDetails();
    }

    // ── Subject (Matière) Management ──

    private void loadEnseignants() {
        List<Map<String, Object>> enseignants = gradeService.findAllEnseignants();
        List<EnseignantItem> items = new java.util.ArrayList<>();
        items.add(new EnseignantItem(0, "(Aucun)"));
        for (Map<String, Object> e : enseignants) {
            items.add(new EnseignantItem((int) e.get("id"), (String) e.get("nom")));
        }
        enseignantCombo.setItems(FXCollections.observableArrayList(items));
    }

    private void refreshMatieres() {
        Classe selected = matiereClasseCombo.getValue();
        if (selected == null) return;
        List<Matiere> matieres = gradeService.findMatieresByClasse(selected.getId());
        matieresList.setItems(FXCollections.observableArrayList(matieres));
    }

    @FXML
    private void handleAddMatiere(ActionEvent event) {
        Classe classe = matiereClasseCombo.getValue();
        String nom = matiereNomField.getText().trim();
        String coeffStr = matiereCoefficientField.getText().trim();

        if (classe == null || nom.isEmpty() || coeffStr.isEmpty()) {
            statusLabel.setText("Veuillez sélectionner une classe et remplir le nom et le coefficient.");
            return;
        }

        double coefficient;
        try {
            coefficient = Double.parseDouble(coeffStr);
            if (coefficient <= 0) {
                statusLabel.setText("Le coefficient doit être positif.");
                return;
            }
        } catch (NumberFormatException e) {
            statusLabel.setText("Coefficient invalide.");
            return;
        }

        Matiere m = new Matiere(nom, coefficient);
        m.setClasseId(classe.getId());

        EnseignantItem enseignant = enseignantCombo.getValue();
        if (enseignant != null && enseignant.id > 0) {
            m.setEnseignantId(enseignant.id);
        }

        gradeService.createMatiere(m);
        matiereNomField.clear();
        matiereCoefficientField.clear();
        statusLabel.setText("Matière '" + nom + "' ajoutée.");
        refreshMatieres();
    }

    @FXML
    private void handleDeleteMatiere(ActionEvent event) {
        Matiere selected = matieresList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            statusLabel.setText("Sélectionnez une matière à supprimer.");
            return;
        }
        gradeService.deleteMatiere(selected.getId());
        statusLabel.setText("Matière supprimée.");
        refreshMatieres();
    }

    /**
     * Simple wrapper for teacher items in the ComboBox.
     */
    public static class EnseignantItem {
        final int id;
        final String nom;

        public EnseignantItem(int id, String nom) {
            this.id = id;
            this.nom = nom;
        }

        @Override
        public String toString() { return nom; }
    }
}
