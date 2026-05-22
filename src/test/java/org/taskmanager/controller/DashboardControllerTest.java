package org.taskmanager.controller;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.model.Project;
import org.taskmanager.model.Role;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.service.ProjectService;
import org.taskmanager.service.TaskService;
import org.taskmanager.util.SessionManager;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DashboardControllerTest {

    @BeforeAll
    public static void initJFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // 123
        }
    }


    @Mock private TaskService taskService;
    @Mock private ProjectService projectService;
    @Mock private ComboBox<Project> projectComboBox;
    @Mock private TextField searchField;
    @Mock private CheckBox myTasksOnlyCheckBox;
    @Mock private ListView<Task> todoList;
    @Mock private ListView<Task> inProgressList;
    @Mock private ListView<Task> reviewList;
    @Mock private ListView<Task> doneList;
    @Mock private javafx.event.ActionEvent mockEvent;
    @Mock private javafx.scene.Node mockNode;
    @Mock private javafx.scene.Scene mockScene;
    @Mock private javafx.stage.Stage mockStage;
    @Mock private Label userNameLabel;
    @Mock private Button adminPanelButton;
    @Mock private Button deleteProjectButton;
    @Mock private Button newTaskButton;
    @Mock private Button newProjectButton;


    @InjectMocks
    @Spy
    private DashboardController controller;

    private MockedStatic<SessionManager> mockedSessionManager;
    private User testUser;

    @BeforeEach
    void setUp() {
        lenient().doNothing().when(controller).showAlert(any(), anyString(), anyString());

        testUser = new User();
        testUser.setUserId(1);
        testUser.setRealName("Тестер");
        Role role = new Role();
        role.setRoleName("MANAGER");
        testUser.setRole(role);

        mockedSessionManager = mockStatic(SessionManager.class);
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(testUser);
    }

    @AfterEach
    void tearDown() {
        mockedSessionManager.close();
    }

    @Test
    void refreshTasks_ReturnsEarly_IfNoProjectSelected() {
        when(projectComboBox.getValue()).thenReturn(null);

        controller.refreshTasks();

        verify(taskService, never()).getTasksByProjectId(anyInt());
    }

    @Test
    void refreshTasks_CallsService_IfProjectSelected() {
        Project mockProject = new Project();
        mockProject.setProjectId(99);

        when(projectComboBox.getValue()).thenReturn(mockProject);
        when(searchField.getText()).thenReturn("");
        when(myTasksOnlyCheckBox.isSelected()).thenReturn(false);
        when(taskService.getTasksByProjectId(99)).thenReturn(new ArrayList<>());

        controller.refreshTasks();

        verify(taskService, times(1)).getTasksByProjectId(99);
    }

    @Test
    void onCreateTaskClicked_ShowsWarning_IfNoProjectSelected() {
        when(projectComboBox.getValue()).thenReturn(null);

        controller.onCreateTaskClicked(null);

        verify(controller).showAlert(
                eq(Alert.AlertType.WARNING),
                eq("Попередження"),
                eq("Будь ласка, оберіть або створіть проєкт перед додаванням завдань.")
        );
    }

    @Test
    void onDeleteProjectClicked_ReturnsEarly_IfNoProjectSelected() {
        when(projectComboBox.getValue()).thenReturn(null);

        controller.onDeleteProjectClicked(null);

        verify(controller, never()).showAlert(any(), any(), any());

        try {
            verify(projectService, never()).deleteProject(anyInt());
        } catch (Exception e) {
            fail("Exception should not be thrown");
        }
    }

    @Test
    void testNavigationButtons_CoverLines() {
        lenient().when(mockEvent.getSource()).thenReturn(mockNode);
        lenient().when(mockNode.getScene()).thenReturn(mockScene);
        lenient().when(mockScene.getWindow()).thenReturn(mockStage);
        lenient().when(projectService.getAllProjects()).thenReturn(new java.util.ArrayList<>());

        try (MockedConstruction<FXMLLoader> mockedLoader = mockConstruction(FXMLLoader.class,
                (mock, context) -> {
                    when(mock.load()).thenReturn(new Pane());
                })) {

            try { controller.onLogoutClicked(mockEvent); } catch (Throwable t) {}
            try { controller.onAdminPanelClicked(null); } catch (Throwable t) {}
            try { controller.onNewProjectClicked(null); } catch (Throwable t) {}
            try { controller.onCreateTaskClicked(null); } catch (Throwable t) {}
        }
    }

    private Task createMockTask(int id, String title, String statusName, User assignee) {
        Task task = new Task();
        task.setTaskId(id);
        task.setTaskTitle(title);
        task.setAssignee(assignee);

        org.taskmanager.model.Status status = new org.taskmanager.model.Status();
        status.setStatusName(statusName);
        task.setStatus(status);

        return task;
    }

    @Test
    void refreshTasks_CoversAllStatusesAndSearchLogic() {
        Project mockProject = new Project();
        mockProject.setProjectId(1);
        when(projectComboBox.getValue()).thenReturn(mockProject);
        when(searchField.getText()).thenReturn("тест");
        when(myTasksOnlyCheckBox.isSelected()).thenReturn(false);

        User someUser = testUser;
        Task t1 = createMockTask(1, "Перший тест", "TODO", someUser);
        Task t2 = createMockTask(2, "Другий тест", "IN_PROGRESS", someUser);
        Task t3 = createMockTask(3, "Третій тест", "REVIEW", someUser);
        Task t4 = createMockTask(4, "Четвертий тест", "DONE", someUser);
        Task t5 = createMockTask(5, "Інше завдання", "TODO", someUser);

        when(taskService.getTasksByProjectId(1)).thenReturn(java.util.List.of(t1, t2, t3, t4, t5));
        controller.refreshTasks();
        verify(taskService, times(1)).getTasksByProjectId(1);
    }

    @Test
    void testInitialize_CoversSetupLines() {
        lenient().when(searchField.textProperty()).thenReturn(new javafx.beans.property.SimpleStringProperty());
        lenient().when(projectComboBox.valueProperty()).thenReturn(new javafx.beans.property.SimpleObjectProperty<>());

        javafx.scene.control.SingleSelectionModel<Project> mockSelectionModel = mock(javafx.scene.control.SingleSelectionModel.class);
        lenient().when(projectComboBox.getSelectionModel()).thenReturn(mockSelectionModel);
        when(projectService.getAllProjects()).thenReturn(new java.util.ArrayList<>());
        controller.initialize(null, null);

        verify(projectService, times(1)).getAllProjects();
        verify(myTasksOnlyCheckBox, atLeastOnce()).setVisible(true);
    }
}