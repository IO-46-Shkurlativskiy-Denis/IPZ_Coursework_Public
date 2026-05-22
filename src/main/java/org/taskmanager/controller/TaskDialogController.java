package org.taskmanager.controller;

import org.taskmanager.dao.StatusDAO;
import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.Project;
import org.taskmanager.model.Status;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.service.TaskService;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class TaskDialogController implements Initializable {

    @FXML private TextField titleField;
    @FXML private TextArea descriptionArea;
    @FXML private ComboBox<User> assigneeComboBox;
    @FXML private ComboBox<String> priorityComboBox;
    @FXML private DatePicker deadlinePicker;

    private Project currentProject;
    private TaskService taskService;
    private UserDAO userDAO;
    private StatusDAO statusDAO;

    public TaskDialogController() {
        this.taskService = new TaskService();
        this.userDAO = new UserDAO();
        this.statusDAO = new StatusDAO();
    }

    public void setCurrentProject(Project project) {
        this.currentProject = project;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        List<User> users = userDAO.findAll();
        List<User> allowedAssignees = new java.util.ArrayList<>();

        for (User user : users) {
            String roleName = user.getRole().getRoleName();

            if ("MANAGER".equals(roleName) || "DEVELOPER".equals(roleName)) {
                allowedAssignees.add(user);
            }
        }

        assigneeComboBox.setItems(javafx.collections.FXCollections.observableArrayList(allowedAssignees));

        priorityComboBox.setItems(FXCollections.observableArrayList("Низький", "Середній", "Високий","Найвищий"));
        priorityComboBox.getSelectionModel().select("Середній");
    }

    @FXML
    void onSaveClicked(ActionEvent event) {
        try {
            String title = titleField.getText().trim();
            String description = descriptionArea.getText().trim();
            User assignee = assigneeComboBox.getValue();
            String priorityStr = priorityComboBox.getValue();

            if (title.isEmpty() || assignee == null || deadlinePicker.getValue() == null) {
                showAlert(Alert.AlertType.WARNING, "Увага", "Будь ласка, заповніть усі обов'язкові поля" +
                        "(Назва, Виконавець, Дедлайн).");
                return;
            }

            int priorityInt = switch (priorityStr) {
                case "Найвищий" -> 4;
                case "Високий" -> 3;
                case "Середній" -> 2;
                case "Низький" -> 1;
                default -> 2;
            };

            Status todoStatus = statusDAO.findByName("TODO");

            Task newTask = new Task();
            newTask.setTaskTitle(title);
            newTask.setDescription(description);
            newTask.setAssignee(assignee);
            newTask.setPriority(priorityInt);
            newTask.setDeadline(deadlinePicker.getValue());
            newTask.setStatus(todoStatus);
            newTask.setProject(this.currentProject);

            taskService.createNewTask(newTask);
            closeWindow(event);

        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Помилка", "Не вдалося зберегти завдання: " + e.getMessage());
        }
    }

    @FXML
    void onCancelClicked(ActionEvent event) {
        closeWindow(event);
    }

    protected void closeWindow(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.close();
    }

    protected void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}