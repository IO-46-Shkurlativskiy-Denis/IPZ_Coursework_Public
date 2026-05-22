package org.taskmanager.controller;

import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.Alert;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.Role;
import org.taskmanager.model.Status;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.service.TaskService;
import org.taskmanager.util.SessionManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskDetailsControllerTest {

    @BeforeAll
    public static void initJFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // 123
        }
    }

    @Mock private Label titleLabel;
    @Mock private Label statusLabel;
    @Mock private Label priorityLabel;
    @Mock private Label creatorLabel;
    @Mock private Label deadlineLabel;
    @Mock private TextArea descriptionArea;
    @Mock private ComboBox<User> assigneeComboBox;
    @Mock private Button saveChangesButton;
    @Mock private UserDAO userDAO;
    @Mock private TaskService taskService;
    @Mock private ActionEvent mockEvent;

    @InjectMocks
    @Spy
    private TaskDetailsController controller;

    private MockedStatic<SessionManager> mockedSessionManager;
    private Task sampleTask;

    @BeforeEach
    void setUp() {
        // Блокуємо вікна та закриття сцени
        lenient().doNothing().when(controller).showAlert(any(), anyString(), anyString());
        lenient().doNothing().when(controller).onCloseClicked(any());

        mockedSessionManager = mockStatic(SessionManager.class);

        sampleTask = new Task();
        sampleTask.setTaskTitle("Тестове завдання");
        sampleTask.setPriority(2);

        Status status = new Status();
        status.setStatusName("TODO");
        sampleTask.setStatus(status);

        User creator = new User();
        creator.setRealName("Автор");
        sampleTask.setCreator(creator);
    }

    @AfterEach
    void tearDown() {
        mockedSessionManager.close();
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
    void initData_FillsFieldsAndDisablesSave_IfUserIsDeveloper() {
        User devUser = createMockUser(1, "DEVELOPER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(devUser);

        User manager = createMockUser(2, "MANAGER");
        User observer = createMockUser(3, "OBSERVER");
        when(userDAO.findAll()).thenReturn(List.of(devUser, manager, observer));

        controller.initData(sampleTask);

        verify(titleLabel).setText("Тестове завдання");
        verify(priorityLabel).setText("Середній");

        ArgumentCaptor<ObservableList<User>> listCaptor = ArgumentCaptor.forClass(ObservableList.class);
        verify(assigneeComboBox).setItems(listCaptor.capture());

        ObservableList<User> filteredUsers = listCaptor.getValue();
        assertEquals(2, filteredUsers.size(), "Має бути лише DEVELOPER та MANAGER");
        assertTrue(filteredUsers.contains(devUser));
        assertTrue(filteredUsers.contains(manager));

        verify(assigneeComboBox).setDisable(true);
        verify(saveChangesButton).setVisible(false);
        verify(saveChangesButton).setManaged(false);
    }

    @Test
    void initData_EnablesSave_IfUserIsAdmin() {
        User adminUser = createMockUser(1, "ADMIN");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(adminUser);

        controller.initData(sampleTask);

        verify(assigneeComboBox, never()).setDisable(true);
        verify(saveChangesButton, never()).setVisible(false);
    }

    @Test
    void onSaveChangesClicked_ShowsWarning_IfNoAssigneeSelected() {
        when(assigneeComboBox.getValue()).thenReturn(null);

        controller.onSaveChangesClicked(mockEvent);

        verify(controller).showAlert(eq(Alert.AlertType.WARNING), eq("Увага"), eq("Будь ласка, оберіть виконавця."));

        try {
            verify(taskService, never()).updateTaskAssignee(any());
        } catch (Exception e) {}
    }

    @Test
    void onSaveChangesClicked_Success_UpdatesTaskAndCloses() throws Exception {
        User adminUser = createMockUser(1, "ADMIN");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(adminUser);
        controller.initData(sampleTask);

        User newAssignee = createMockUser(5, "DEVELOPER");
        when(assigneeComboBox.getValue()).thenReturn(newAssignee);

        controller.onSaveChangesClicked(mockEvent);

        verify(taskService, times(1)).updateTaskAssignee(sampleTask);
        verify(controller).showAlert(eq(Alert.AlertType.INFORMATION), eq("Успіх"), eq("Виконавця завдання успішно змінено!"));
        verify(controller).onCloseClicked(mockEvent);
    }

    @Test
    void onSaveChangesClicked_ShowsWarning_OnIllegalAccessException() throws Exception {
        User adminUser = createMockUser(1, "ADMIN");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(adminUser);
        controller.initData(sampleTask);

        User newAssignee = createMockUser(5, "DEVELOPER");
        when(assigneeComboBox.getValue()).thenReturn(newAssignee);

        doThrow(new IllegalAccessException("Немає прав")).when(taskService).updateTaskAssignee(any());

        controller.onSaveChangesClicked(mockEvent);

        verify(controller).showAlert(eq(Alert.AlertType.WARNING), eq("Відмова в доступі"), eq("Немає прав"));
        verify(controller, never()).onCloseClicked(any());
    }
}