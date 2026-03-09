package app.scolaris.auth.ui;

import app.scolaris.auth.model.Utilisateur;
import app.scolaris.auth.service.UserService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Optional;

/**
 * Admin-only screen for managing staff accounts.
 */
public class UserManagementController {

    @FXML private TableView<Utilisateur> userTable;
    @FXML private TableColumn<Utilisateur, String> colNom;
    @FXML private TableColumn<Utilisateur, String> colEmail;
    @FXML private TableColumn<Utilisateur, String> colRole;
    @FXML private TableColumn<Utilisateur, String> colStatut;
    @FXML private TableColumn<Utilisateur, Void> colActions;

    private final UserService userService = new UserService();

    @FXML
    private void initialize() {
        setupColumns();
        refresh();
    }

    private void setupColumns() {
        colNom.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getNom()));
        colEmail.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getEmail()));
        colRole.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getRole().name()));
        colStatut.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().isActif() ? "Actif" : "Inactif"));

        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    setStyle("Actif".equals(item)
                            ? "-fx-text-fill: #2E7D32; -fx-font-weight: bold;"
                            : "-fx-text-fill: #C62828; -fx-font-weight: bold;");
                }
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnEdit = new Button("Modifier");
            private final Button btnResetPw = new Button("Mot de passe");
            private final Button btnToggle = new Button();
            private final HBox box = new HBox(6, btnEdit, btnResetPw, btnToggle);

            {
                btnEdit.setOnAction(e -> handleEditUser(getTableView().getItems().get(getIndex())));
                btnResetPw.setOnAction(e -> handleResetPassword(getTableView().getItems().get(getIndex())));
                btnToggle.setOnAction(e -> handleToggleActive(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Utilisateur u = getTableView().getItems().get(getIndex());
                    btnToggle.setText(u.isActif() ? "Désactiver" : "Activer");
                    setGraphic(box);
                }
            }
        });
    }

    private void refresh() {
        List<Utilisateur> users = userService.findAll();
        userTable.setItems(FXCollections.observableArrayList(users));
    }

    @FXML
    private void handleNewUser(ActionEvent event) {
        Dialog<Utilisateur> dialog = createUserDialog("Nouvel utilisateur", null);
        dialog.showAndWait().ifPresent(u -> refresh());
    }

    private void handleEditUser(Utilisateur user) {
        Dialog<Utilisateur> dialog = createUserDialog("Modifier l'utilisateur", user);
        dialog.showAndWait().ifPresent(u -> refresh());
    }

    private void handleResetPassword(Utilisateur user) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Réinitialiser le mot de passe");
        dialog.setHeaderText("Nouveau mot de passe pour " + user.getNom());
        dialog.setContentText("Mot de passe:");
        dialog.showAndWait().ifPresent(newPw -> {
            if (!newPw.isBlank() && newPw.length() >= 6) {
                userService.resetPassword(user.getId(), newPw);
                new Alert(Alert.AlertType.INFORMATION, "Mot de passe réinitialisé avec succès.").showAndWait();
            } else {
                new Alert(Alert.AlertType.WARNING, "Le mot de passe doit contenir au moins 6 caractères.").showAndWait();
            }
        });
    }

    private void handleToggleActive(Utilisateur user) {
        if (user.isActif()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Désactiver le compte de " + user.getNom() + " ?",
                    ButtonType.YES, ButtonType.NO);
            confirm.showAndWait().ifPresent(r -> {
                if (r == ButtonType.YES) {
                    userService.deactivate(user.getId());
                    refresh();
                }
            });
        } else {
            userService.activate(user.getId());
            refresh();
        }
    }

    private Dialog<Utilisateur> createUserDialog(String title, Utilisateur existing) {
        Dialog<Utilisateur> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 20, 10, 10));

        TextField nomField = new TextField();
        nomField.setPromptText("Nom complet");
        TextField emailField = new TextField();
        emailField.setPromptText("nom@scolaris.local");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Mot de passe");
        ComboBox<Utilisateur.Role> roleBox = new ComboBox<>();
        roleBox.getItems().addAll(Utilisateur.Role.values());
        roleBox.setValue(Utilisateur.Role.ENSEIGNANT);

        if (existing != null) {
            nomField.setText(existing.getNom());
            emailField.setText(existing.getEmail());
            roleBox.setValue(existing.getRole());
            passwordField.setPromptText("(inchangé si vide)");
        }

        grid.add(new Label("Nom:"), 0, 0);
        grid.add(nomField, 1, 0);
        grid.add(new Label("Email:"), 0, 1);
        grid.add(emailField, 1, 1);
        if (existing == null) {
            grid.add(new Label("Mot de passe:"), 0, 2);
            grid.add(passwordField, 1, 2);
        }
        grid.add(new Label("Rôle:"), 0, 3);
        grid.add(roleBox, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                String nom = nomField.getText().trim();
                String email = emailField.getText().trim();
                Utilisateur.Role role = roleBox.getValue();

                if (nom.isBlank() || email.isBlank()) {
                    new Alert(Alert.AlertType.WARNING, "Le nom et l'email sont obligatoires.").showAndWait();
                    return null;
                }

                if (existing == null) {
                    String pw = passwordField.getText();
                    if (pw.isBlank() || pw.length() < 6) {
                        new Alert(Alert.AlertType.WARNING, "Le mot de passe doit contenir au moins 6 caractères.").showAndWait();
                        return null;
                    }
                    return userService.create(nom, email, pw, role);
                } else {
                    userService.update(existing.getId(), nom, email, role);
                    return existing;
                }
            }
            return null;
        });

        return dialog;
    }
}
