package app.scolaris.student.ui;

import app.scolaris.academic.model.Classe;
import app.scolaris.academic.service.AcademicService;
import app.scolaris.student.model.Eleve;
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
import java.util.List;

public class StudentListController {

    @FXML private TextField searchField;
    @FXML private ComboBox<Classe> classeFilter;
    @FXML private ComboBox<String> statutFilter;
    @FXML private TableView<Eleve> studentTable;
    @FXML private TableColumn<Eleve, String> colNom;
    @FXML private TableColumn<Eleve, String> colPrenom;
    @FXML private TableColumn<Eleve, String> colDateNaissance;
    @FXML private TableColumn<Eleve, String> colGenre;
    @FXML private TableColumn<Eleve, String> colStatut;
    @FXML private TableColumn<Eleve, String> colTuteur;

    private final StudentService studentService = new StudentService();
    private final AcademicService academicService = new AcademicService();

    @FXML
    public void initialize() {
        colNom.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getNom()));
        colPrenom.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPrenom()));
        colDateNaissance.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getDateNaissance() != null ? data.getValue().getDateNaissance().toString() : ""));
        colGenre.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getGenre().name()));
        colStatut.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatut().name()));
        colTuteur.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTuteurNom()));

        // Populate class filter
        List<Classe> classes = academicService.findAllClasses();
        classeFilter.setItems(FXCollections.observableArrayList(classes));

        // Populate status filter
        statutFilter.setItems(FXCollections.observableArrayList("Tous", "ACTIF", "ARCHIVE", "DIPLOME"));
        statutFilter.setValue("Tous");

        // Double-click to open detail
        studentTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                Eleve selected = studentTable.getSelectionModel().getSelectedItem();
                if (selected != null) openDetail(selected);
            }
        });

        handleSearch(null);
    }

    @FXML
    private void handleSearch(ActionEvent event) {
        String query = searchField.getText();
        Classe selectedClasse = classeFilter.getValue();
        Integer classeId = selectedClasse != null ? selectedClasse.getId() : null;
        String statutStr = statutFilter.getValue();
        Eleve.Statut statut = null;
        if (statutStr != null && !"Tous".equals(statutStr)) {
            statut = Eleve.Statut.valueOf(statutStr);
        }
        List<Eleve> results = studentService.search(query, classeId, statut);
        studentTable.setItems(FXCollections.observableArrayList(results));
    }

    @FXML
    private void handleNew(ActionEvent event) {
        navigateTo("/fxml/student-form.fxml");
    }

    private void openDetail(Eleve eleve) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/student-detail.fxml"));
            Parent view = loader.load();
            StudentDetailController controller = loader.getController();
            controller.setEleve(eleve);
            StackPane contentPane = (StackPane) studentTable.getScene().lookup("#contentPane");
            if (contentPane != null) {
                contentPane.getChildren().setAll(view);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void navigateTo(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            StackPane contentPane = (StackPane) studentTable.getScene().lookup("#contentPane");
            if (contentPane != null) {
                contentPane.getChildren().setAll(view);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
