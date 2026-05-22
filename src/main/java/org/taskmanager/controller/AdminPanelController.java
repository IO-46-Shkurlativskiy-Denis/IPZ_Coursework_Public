package org.taskmanager.controller;

import org.mindrot.jbcrypt.BCrypt;
import org.taskmanager.dao.RoleDAO;
import org.taskmanager.dao.TaskDAO;
import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.Role;
import org.taskmanager.model.User;
import org.taskmanager.util.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class AdminPanelController implements Initializable {

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> roleColumn;

    @FXML private TextField usernameField;
    @FXML private TextField realNameField;
    @FXML private PasswordField passwordField;
    @FXML private ComboBox<Role> roleComboBox;

    private UserDAO userDAO = new UserDAO();
    private RoleDAO roleDAO = new RoleDAO();
    private TaskDAO taskDAO = new TaskDAO();
    private ObservableList<User> usersData = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        roleColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(cellData.getValue().getRole().getRoleName())
        );

        List<Role> roles = roleDAO.findAll();
        roleComboBox.setItems(FXCollections.observableArrayList(roles));
        if (!roles.isEmpty()) roleComboBox.getSelectionModel().selectFirst();

        refreshTable();
    }

    private void refreshTable() {
        usersData.clear();
        usersData.addAll(userDAO.findAll());
        usersTable.setItems(usersData);
    }

    @FXML
    void onAddUserClicked(ActionEvent event) {
        String username = usernameField.getText().trim();
        String realName = realNameField.getText().trim();
        String password = passwordField.getText();
        Role selectedRole = roleComboBox.getValue();

        if (username.isEmpty() || realName.isEmpty() || password.isEmpty() || selectedRole == null) {
            showAlert(Alert.AlertType.WARNING, "Помилка", "Заповніть усі поля!");
            return;
        }

        if (userDAO.findByUsername(username) != null) {
            showAlert(Alert.AlertType.ERROR, "Помилка", "Користувач з таким логіном вже існує!");
            return;
        }

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setRealName(realName);
        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());
        newUser.setPasswordHash(hashedPassword);newUser.setRole(selectedRole);

        userDAO.save(newUser);
        usernameField.clear();
        realNameField.clear();
        passwordField.clear();

        refreshTable();
    }

    @FXML
    void onDeleteUserClicked() {
        User selectedUser = usersTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            showAlert(Alert.AlertType.WARNING, "Увага", "Будь ласка, оберіть користувача для видалення.");
            return;
        }
        if (selectedUser.getUserId() == SessionManager.getCurrentUser().getUserId()) {
            showAlert(Alert.AlertType.ERROR, "Відмова", "Ви не можете видалити власний обліковий запис!");
            return;
        }
        if (taskDAO.hasTasksForUser(selectedUser.getUserId())) {
            showAlert(Alert.AlertType.WARNING, "Неможливо видалити",
                    "Цей користувач є виконавцем або автором існуючих завдань.\n\n" +
                            "Спершу видаліть ці завдання або призначте їх іншому працівнику.");
            return;
        }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION,
                "Ви впевнені, що хочете видалити користувача '" + selectedUser.getRealName() + "'?",
                ButtonType.YES, ButtonType.NO);

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                userDAO.delete(selectedUser.getUserId());
                refreshTable();
            }
        });
    }

    protected void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
