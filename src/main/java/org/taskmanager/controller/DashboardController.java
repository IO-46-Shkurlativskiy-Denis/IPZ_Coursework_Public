package org.taskmanager.controller;

import javafx.scene.control.*;
import org.taskmanager.model.Project;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.service.ProjectService;
import org.taskmanager.service.TaskService;
import org.taskmanager.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

public class DashboardController implements Initializable {

    @FXML Label userNameLabel;
    @FXML ListView<Task> todoList;
    @FXML ListView<Task> inProgressList;
    @FXML ListView<Task> reviewList;
    @FXML ListView<Task> doneList;
    @FXML TextField searchField;
    @FXML ComboBox<Project> projectComboBox;
    @FXML Button adminPanelButton;
    @FXML Button deleteProjectButton;
    @FXML Button newTaskButton;
    @FXML Button newProjectButton;
    @FXML CheckBox myTasksOnlyCheckBox;

    TaskService taskService = new TaskService();
    ProjectService projectService = new ProjectService();

    private final ObservableList<Task> todoData = FXCollections.observableArrayList();
    private final ObservableList<Task> inProgressData = FXCollections.observableArrayList();
    private final ObservableList<Task> reviewData = FXCollections.observableArrayList();
    private final ObservableList<Task> doneData = FXCollections.observableArrayList();

    public DashboardController() {
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (SessionManager.getCurrentUser() != null) {
            userNameLabel.setText("Вітаємо, " + SessionManager.getCurrentUser().getRealName());
        }

        todoList.setItems(todoData);
        inProgressList.setItems(inProgressData);
        reviewList.setItems(reviewData);
        doneList.setItems(doneData);

        setupListView(todoList);
        setupListView(inProgressList);
        setupListView(reviewList);
        setupListView(doneList);

        setupDropTarget(todoList, "TODO");
        setupDropTarget(inProgressList, "IN_PROGRESS");
        setupDropTarget(reviewList, "REVIEW");
        setupDropTarget(doneList, "DONE");

        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            refreshTasks();
        });

        List<Project> projects = projectService.getAllProjects();
        projectComboBox.setItems(FXCollections.observableArrayList(projects));

        if (!projects.isEmpty()) {
            projectComboBox.getSelectionModel().selectFirst();
        }

        projectComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                refreshTasks();
            }
        });

        User currentUser = SessionManager.getCurrentUser();
        if (currentUser != null) {
            String roleName = currentUser.getRole().getRoleName();

            if (!roleName.equals("ADMIN")) {
                adminPanelButton.setVisible(false);
                adminPanelButton.setManaged(false);
            }

            if (!roleName.equals("ADMIN") && !roleName.equals("MANAGER")) {
                deleteProjectButton.setVisible(false);
                deleteProjectButton.setManaged(false);
            }

            if (roleName.equals("DEVELOPER") || roleName.equals("OBSERVER")) {
                newTaskButton.setVisible(false);
                newTaskButton.setManaged(false);

                newProjectButton.setVisible(false);
                newProjectButton.setManaged(false);
            }

            myTasksOnlyCheckBox.setVisible(roleName.equals("MANAGER") || roleName.equals("DEVELOPER"));
        }


        refreshTasks();
    }

    @FXML
    protected void refreshTasks() {
        todoData.clear();
        inProgressData.clear();
        reviewData.clear();
        doneData.clear();

        Project selectedProject = projectComboBox.getValue();
        if (selectedProject == null) {
            return;
        }

        List<Task> tasks = taskService.getTasksByProjectId(selectedProject.getProjectId());

        String searchText = searchField.getText() == null ? "" : searchField.getText().toLowerCase().trim();

        User currentUser = SessionManager.getCurrentUser();

        boolean showOnlyMine = myTasksOnlyCheckBox != null && myTasksOnlyCheckBox.isSelected();

        for (Task task : tasks) {
            boolean matchesSearch = searchText.isEmpty()
                    || task.getTaskTitle().toLowerCase().contains(searchText)
                    || (task.getAssignee() != null && task.getAssignee().getRealName().toLowerCase().contains(searchText));

            boolean matchesUser = true;

            if (showOnlyMine) {
                if (task.getAssignee() == null || task.getAssignee().getUserId() != currentUser.getUserId()) {
                    matchesUser = false;
                }
            }

            if (matchesSearch && matchesUser) {
                String statusName = task.getStatus().getStatusName();
                switch (statusName) {
                    case "TODO" -> todoData.add(task);
                    case "IN_PROGRESS" -> inProgressData.add(task);
                    case "REVIEW" -> reviewData.add(task);
                    case "DONE" -> doneData.add(task);
                }
            }
        }
    }

    private void setupListView(ListView<Task> listView) {
        String roleName = SessionManager.getCurrentUser().getRole().getRoleName();

        boolean isObserver = roleName.equals("OBSERVER");
        boolean canDelete = roleName.equals("ADMIN") || roleName.equals("MANAGER");

        listView.setCellFactory(param -> {
            ListCell<Task> cell = new ListCell<>() {
                @Override
                protected void updateItem(Task task, boolean empty) {
                    super.updateItem(task, empty);
                    if (empty || task == null) {
                        setText(null);
                        setGraphic(null);
                        setStyle("");
                    } else {
                        String taskText = task.getTaskTitle() + "\n" +
                                task.getAssignee().getRealName();
                        setText(taskText);

                        String cursorStyle = isObserver ? "-fx-cursor: default;" : "-fx-cursor: hand;";
                        setStyle("-fx-background-color: white; -fx-border-color: #cccccc; -fx-border-radius: 3;" +
                                "-fx-padding: 10; -fx-text-fill: black; " + cursorStyle);

                        if (canDelete) {
                            ContextMenu contextMenu = new ContextMenu();
                            MenuItem deleteMenuItem = new MenuItem("Видалити завдання");
                            deleteMenuItem.setOnAction(event -> {
                                Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Видалити завдання '"
                                        + task.getTaskTitle() + "'?", ButtonType.YES, ButtonType.NO);
                                alert.showAndWait().ifPresent(response -> {
                                    if (response == ButtonType.YES) {
                                        try {
                                            taskService.deleteTask(task.getTaskId());
                                            refreshTasks();
                                        } catch (IllegalAccessException e) {
                                            showAlert(Alert.AlertType.WARNING, "Відмова в доступі", e.getMessage());
                                        }
                                    }
                                });
                            });
                            contextMenu.getItems().add(deleteMenuItem);
                            setContextMenu(contextMenu);
                        } else {
                            setContextMenu(null);
                        }
                    }
                }
            };

            cell.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !cell.isEmpty()) {
                    Task clickedTask = cell.getItem();
                    openTaskDetails(clickedTask);
                }
            });

            if (!isObserver) {
                cell.setOnDragDetected(event -> {
                    if (cell.getItem() == null) return;
                    javafx.scene.input.Dragboard db = cell.startDragAndDrop(javafx.scene.input.TransferMode.MOVE);
                    javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
                    content.putString(String.valueOf(cell.getItem().getTaskId()));
                    db.setContent(content);
                    event.consume();
                });
            }

            return cell;
        });
    }

    private void setupDropTarget(ListView<Task> targetList, String targetStatusName) {
        boolean isObserver = SessionManager.getCurrentUser().getRole().getRoleName().equals("OBSERVER");
        if (isObserver) return;

        targetList.setOnDragOver(event -> {
            if (event.getGestureSource() != targetList && event.getDragboard().hasString()) {
                event.acceptTransferModes(javafx.scene.input.TransferMode.MOVE);
            }
            event.consume();
        });

        targetList.setOnDragEntered(event -> {
            if (event.getGestureSource() != targetList && event.getDragboard().hasString()) {
                targetList.setStyle("-fx-background-color: #e2f0d9; -fx-border-color: #28a745; -fx-border-width: 2; -fx-border-radius: 5;");
            }
        });

        targetList.setOnDragExited(event -> {
            targetList.setStyle("");
        });

        targetList.setOnDragDropped(event -> {
            javafx.scene.input.Dragboard db = event.getDragboard();
            boolean success = false;

            if (db.hasString()) {
                int draggedTaskId = Integer.parseInt(db.getString());

                try {
                    taskService.updateTaskStatusByName(draggedTaskId, targetStatusName);

                    refreshTasks();
                    success = true;

                } catch (RuntimeException e) {
                    return;
                }
            }

            event.setDropCompleted(success);
            event.consume();
        });
    }

    @FXML
    void onCreateTaskClicked(ActionEvent event) {
        Project selectedProject = projectComboBox.getValue();
        if (selectedProject == null) {
            showAlert(Alert.AlertType.WARNING, "Попередження", "Будь ласка, оберіть або створіть проєкт перед додаванням завдань.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/TaskDialogView.fxml"));
            Parent root = loader.load();

            TaskDialogController dialogController = loader.getController();

            dialogController.setCurrentProject(selectedProject);

            Stage stage = new Stage();
            stage.setTitle("Створення нового завдання");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));

            stage.showAndWait();

            refreshTasks();

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Помилка", "Не вдалося відкрити вікно створення завдання.");
        }
    }

    @FXML
    void onLogoutClicked(ActionEvent event) {
        SessionManager.clearSession();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/LoginView.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setTitle("Авторизація");
            stage.setScene(new Scene(root, 400, 400));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void onNewProjectClicked(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/ProjectDialogView.fxml"));
            Parent root = loader.load();

            Stage dialogStage = new Stage();
            dialogStage.setTitle("Створення проєкту");
            dialogStage.initModality(Modality.APPLICATION_MODAL);
            dialogStage.setScene(new Scene(root));
            dialogStage.showAndWait();

            List<Project> updatedProjects = projectService.getAllProjects();
            projectComboBox.setItems(FXCollections.observableArrayList(updatedProjects));

            if (!updatedProjects.isEmpty()) {
                projectComboBox.getSelectionModel().select(updatedProjects.get(updatedProjects.size() - 1));
            }

        } catch (IOException e) {
            //123
        }
    }

    @FXML
    void onAdminPanelClicked(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AdminPanelView.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.setTitle("Управління користувачами");
            stage.setScene(new Scene(root, 775, 500));
            stage.show();
        } catch (IOException e) {
            //123
        }
    }

    @FXML
    void onDeleteProjectClicked(ActionEvent event) {
        Project selectedProject = projectComboBox.getValue();

        if (selectedProject == null) {
            return;
        }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Підтвердження видалення");
        confirmAlert.setHeaderText("Видалення проєкту: " + selectedProject.getProjectTitle());
        confirmAlert.setContentText("Ви впевнені, що хочете видалити цей проєкт? Цю дію неможливо скасувати.");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    projectService.deleteProject(selectedProject.getProjectId());

                    List<Project> updatedProjects = projectService.getAllProjects();
                    projectComboBox.setItems(FXCollections.observableArrayList(updatedProjects));

                    if (!updatedProjects.isEmpty()) {
                        projectComboBox.getSelectionModel().selectFirst();
                    } else {
                        todoData.clear();
                        inProgressData.clear();
                        reviewData.clear();
                        doneData.clear();
                    }

                } catch (IllegalAccessException e) {
                    showAlert(Alert.AlertType.WARNING, "Відмова в доступі", e.getMessage());
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Помилка", e.getMessage());
                }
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

    private void openTaskDetails(Task task) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/TaskDetailsView.fxml"));
            Parent root = loader.load();

            TaskDetailsController controller = loader.getController();
            controller.initData(task);

            Stage stage = new Stage();
            stage.setTitle("Деталі завдання");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));

            stage.showAndWait();

            refreshTasks();

        } catch (IOException e) {
            //123
        }
    }
}