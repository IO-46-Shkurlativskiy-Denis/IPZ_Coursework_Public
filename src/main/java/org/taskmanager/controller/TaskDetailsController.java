package org.taskmanager.controller;

import javafx.scene.control.*;
import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.stage.Stage;
import org.taskmanager.model.User;
import org.taskmanager.service.TaskService;
import org.taskmanager.util.SessionManager;

import java.util.List;

public class TaskDetailsController {

    @FXML private Label titleLabel;
    @FXML private Label statusLabel;
    @FXML private Label priorityLabel;
    @FXML private Label creatorLabel;
    @FXML private Label deadlineLabel;
    @FXML private TextArea descriptionArea;
    @FXML private ComboBox<User> assigneeComboBox;
    @FXML private Button saveChangesButton;

    private Task currentTask;
    private UserDAO userDAO = new UserDAO();
    private TaskService taskService = new TaskService();

    public void initData(Task task) {
        titleLabel.setText(task.getTaskTitle());
        statusLabel.setText(task.getStatus().getStatusName());
        creatorLabel.setText(task.getCreator().getRealName());
        deadlineLabel.setText(task.getDeadline() != null ? task.getDeadline().toString() : "Без дедлайну");
        descriptionArea.setText(task.getDescription() != null ? task.getDescription() : "Опис відсутній.");
        this.currentTask = task;

        String priorityText = switch (task.getPriority()) {
            case 4 -> "Найвищий";
            case 3 -> "Високий";
            case 2 -> "Середній";
            case 1 -> "Низький";
            default -> "Не визначено";
        };
        priorityLabel.setText(priorityText);

        List<User> allUsers = userDAO.findAll();
        List<User> allowedAssignees = new java.util.ArrayList<>();
        for (User user : allUsers) {
            String roleName = user.getRole().getRoleName();
            if ("MANAGER".equals(roleName) || "DEVELOPER".equals(roleName)) {
                allowedAssignees.add(user);
            }
        }
        assigneeComboBox.setItems(javafx.collections.FXCollections.observableArrayList(allowedAssignees));

        assigneeComboBox.setValue(task.getAssignee());

        User currentUser = SessionManager.getCurrentUser();
        String roleName = currentUser.getRole().getRoleName();

        boolean isManagerOrAdmin = roleName.equals("MANAGER") || roleName.equals("ADMIN");

        if (!isManagerOrAdmin) {
            assigneeComboBox.setDisable(true);
            saveChangesButton.setVisible(false);
            saveChangesButton.setManaged(false);
        }
    }

    @FXML
    void onSaveChangesClicked(ActionEvent event) {
        User selectedAssignee = assigneeComboBox.getValue();

        if (selectedAssignee == null) {
            showAlert(Alert.AlertType.WARNING, "Увага", "Будь ласка, оберіть виконавця.");
            return;
        }

        try {
            currentTask.setAssignee(selectedAssignee);
            taskService.updateTaskAssignee(currentTask);
            showAlert(Alert.AlertType.INFORMATION, "Успіх", "Виконавця завдання успішно змінено!");
            onCloseClicked(event);
        } catch (IllegalAccessException e) {
            showAlert(Alert.AlertType.WARNING, "Відмова в доступі", e.getMessage());
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Помилка", "Не вдалося оновити виконавця: " + e.getMessage());
        }
    }

    @FXML
    protected void onCloseClicked(ActionEvent event) {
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