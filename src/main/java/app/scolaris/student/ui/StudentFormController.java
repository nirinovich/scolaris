package app.scolaris.student.ui;

import app.scolaris.academic.model.AnneeScolaire;
import app.scolaris.academic.model.Classe;
import app.scolaris.academic.service.AcademicService;
import app.scolaris.student.model.Eleve;
import app.scolaris.student.service.StudentService;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.Optional;

public class StudentFormController {

    @FXML private Label formTitle;
    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private DatePicker dateNaissancePicker;
    @FXML private ComboBox<Eleve.Genre> genreCombo;
    @FXML private TextField tuteurNomField;
    @FXML private TextField tuteurContactField;
    @FXML private ComboBox<Classe> classeCombo;
    @FXML private Label errorLabel;

    private final StudentService studentService = new StudentService();
    private final AcademicService academicService = new AcademicService();
    private Eleve editingEleve;

    @FXML
    public void initialize() {
        genreCombo.setItems(FXCollections.observableArrayList(Eleve.Genre.values()));
        genreCombo.setValue(Eleve.Genre.M);

        academicService.findActiveAnneeScolaire().ifPresent(annee -> {
            classeCombo.setItems(FXCollections.observableArrayList(
                    academicService.findClassesByAnnee(annee.getId())));
        });
    }

    public void setEleve(Eleve eleve) {
        this.editingEleve = eleve;
        formTitle.setText("Modifier l'élève");
        nomField.setText(eleve.getNom());
        prenomField.setText(eleve.getPrenom());
        dateNaissancePicker.setValue(eleve.getDateNaissance());
        genreCombo.setValue(eleve.getGenre());
        tuteurNomField.setText(eleve.getTuteurNom());
        tuteurContactField.setText(eleve.getTuteurContact());
    }

    @FXML
    private void handleSave(ActionEvent event) {
        errorLabel.setText("");

        // Validation
        if (nomField.getText().isBlank() || prenomField.getText().isBlank()) {
            errorLabel.setText("Le nom et le prénom sont obligatoires.");
            return;
        }
        if (dateNaissancePicker.getValue() == null) {
            errorLabel.setText("La date de naissance est obligatoire.");
            return;
        }
        if (tuteurNomField.getText().isBlank()) {
            errorLabel.setText("Le nom du tuteur est obligatoire.");
            return;
        }

        try {
            if (editingEleve == null) {
                // Create new student
                Eleve e = new Eleve();
                e.setNom(nomField.getText().trim());
                e.setPrenom(prenomField.getText().trim());
                e.setDateNaissance(dateNaissancePicker.getValue());
                e.setGenre(genreCombo.getValue());
                e.setTuteurNom(tuteurNomField.getText().trim());
                e.setTuteurContact(tuteurContactField.getText().trim());
                e.setStatut(Eleve.Statut.ACTIF);
                studentService.createStudent(e);

                // Enroll in selected class if chosen
                Classe selectedClasse = classeCombo.getValue();
                if (selectedClasse != null) {
                    Optional<AnneeScolaire> activeAnnee = academicService.findActiveAnneeScolaire();
                    activeAnnee.ifPresent(annee ->
                            studentService.enroll(e.getId(), selectedClasse.getId(), annee.getId()));
                }
            } else {
                // Update existing student
                editingEleve.setNom(nomField.getText().trim());
                editingEleve.setPrenom(prenomField.getText().trim());
                editingEleve.setDateNaissance(dateNaissancePicker.getValue());
                editingEleve.setGenre(genreCombo.getValue());
                editingEleve.setTuteurNom(tuteurNomField.getText().trim());
                editingEleve.setTuteurContact(tuteurContactField.getText().trim());
                studentService.updateStudent(editingEleve);
            }

            navigateTo("/fxml/student-list.fxml");
        } catch (Exception e) {
            errorLabel.setText("Erreur: " + e.getMessage());
        }
    }

    @FXML
    private void handleCancel(ActionEvent event) {
        navigateTo("/fxml/student-list.fxml");
    }

    private void navigateTo(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            StackPane contentPane = (StackPane) nomField.getScene().lookup("#contentPane");
            if (contentPane != null) {
                contentPane.getChildren().setAll(view);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
