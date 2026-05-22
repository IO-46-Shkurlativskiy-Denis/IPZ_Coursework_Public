package org.taskmanager.controller;

import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.dao.StatusDAO;
import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.Project;
import org.taskmanager.model.Role;
import org.taskmanager.model.Status;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.service.TaskService;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskDialogControllerTest {

    @BeforeAll
    public static void initJFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            //123
        }
    }

    @Mock private TextField titleField;
    @Mock private TextArea descriptionArea;
    @Mock private ComboBox<User> assigneeComboBox;
    @Mock private ComboBox<String> priorityComboBox;
    @Mock private DatePicker deadlinePicker;
    @Mock private SingleSelectionModel<String> prioritySelectionModel;
    @Mock private TaskService taskService;
    @Mock private UserDAO userDAO;
    @Mock private StatusDAO statusDAO;
    @Mock private ActionEvent mockEvent;

    @InjectMocks
    @Spy
    private TaskDialogController controller;

    @BeforeEach
    void setUp() {
        lenient().doNothing().when(controller).showAlert(any(), anyString(), anyString());
        lenient().doNothing().when(controller).closeWindow(any());
    }

    private User createMockUser(int id, String roleName) {
        User user = new User();
        user.setUserId(id);
        Role role = new Role();
        role.setRoleName(roleName);
        user.setRole(role);
        return user;
    }

    @Test
    void initialize_FiltersUsersAndSetsPriorities() {
        User admin = createMockUser(1, "ADMIN");
        User manager = createMockUser(2, "MANAGER");
        User dev = createMockUser(3, "DEVELOPER");
        User observer = createMockUser(4, "OBSERVER");

        when(userDAO.findAll()).thenReturn(List.of(admin, manager, dev, observer));
        when(priorityComboBox.getSelectionModel()).thenReturn(prioritySelectionModel);

        controller.initialize(null, null);

        ArgumentCaptor<ObservableList<User>> listCaptor = ArgumentCaptor.forClass(ObservableList.class);
        verify(assigneeComboBox).setItems(listCaptor.capture());

        ObservableList<User> allowedUsers = listCaptor.getValue();
        assertEquals(2, allowedUsers.size());
        assertTrue(allowedUsers.contains(manager));
        assertTrue(allowedUsers.contains(dev));

        verify(prioritySelectionModel).select("Середній");
    }

    @Test
    void onSaveClicked_ShowsWarning_IfMandatoryFieldsAreEmpty() {
        when(titleField.getText()).thenReturn("");
        when(descriptionArea.getText()).thenReturn("");
        when(assigneeComboBox.getValue()).thenReturn(null);

        controller.onSaveClicked(mockEvent);

        verify(controller).showAlert(eq(Alert.AlertType.WARNING), eq("Увага"), contains("заповніть усі обов'язкові поля"));

        try {
            verify(taskService, never()).createNewTask(any());
        } catch (Exception e) {}
    }

    @Test
    void onSaveClicked_Success_CreatesTaskAndClosesWindow() throws Exception {
        when(titleField.getText()).thenReturn("Зробити тести");
        when(descriptionArea.getText()).thenReturn("Покрити код на 70%");

        User mockAssignee = createMockUser(5, "DEVELOPER");
        when(assigneeComboBox.getValue()).thenReturn(mockAssignee);

        when(priorityComboBox.getValue()).thenReturn("Найвищий");
        when(deadlinePicker.getValue()).thenReturn(LocalDate.of(2026, 12, 31));

        Status mockStatus = new Status();
        mockStatus.setStatusName("TODO");
        when(statusDAO.findByName("TODO")).thenReturn(mockStatus);

        Project currentProject = new Project();
        currentProject.setProjectId(10);
        controller.setCurrentProject(currentProject);

        controller.onSaveClicked(mockEvent);

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);
        verify(taskService, times(1)).createNewTask(taskCaptor.capture());

        Task capturedTask = taskCaptor.getValue();

        assertEquals("Зробити тести", capturedTask.getTaskTitle());
        assertEquals("Покрити код на 70%", capturedTask.getDescription());
        assertEquals(mockAssignee, capturedTask.getAssignee());
        assertEquals(4, capturedTask.getPriority());
        assertEquals(LocalDate.of(2026, 12, 31), capturedTask.getDeadline());
        assertEquals(mockStatus, capturedTask.getStatus());
        assertEquals(currentProject, capturedTask.getProject());

        // Вікно має закритися
        verify(controller).closeWindow(mockEvent);
    }

    @Test
    void onSaveClicked_ShowsError_IfServiceThrowsException() throws Exception {
        when(titleField.getText()).thenReturn("Проблемне завдання");
        when(descriptionArea.getText()).thenReturn("");
        when(assigneeComboBox.getValue()).thenReturn(createMockUser(1, "DEVELOPER"));
        when(priorityComboBox.getValue()).thenReturn("Низький");
        when(deadlinePicker.getValue()).thenReturn(LocalDate.now());

        doThrow(new Exception("Помилка бази даних")).when(taskService).createNewTask(any());

        controller.onSaveClicked(mockEvent);

        verify(controller).showAlert(eq(Alert.AlertType.ERROR), eq("Помилка"), contains("Помилка бази даних"));
        verify(controller, never()).closeWindow(any());
    }

    @Test
    void onCancelClicked_ClosesWindow() {
        controller.onCancelClicked(mockEvent);
        verify(controller, times(1)).closeWindow(mockEvent);
    }
}