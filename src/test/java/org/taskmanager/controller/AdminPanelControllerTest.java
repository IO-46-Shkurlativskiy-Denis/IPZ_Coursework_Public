package org.taskmanager.controller;

import javafx.application.Platform;
import javafx.scene.control.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.dao.RoleDAO;
import org.taskmanager.dao.TaskDAO;
import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.Role;
import org.taskmanager.model.User;
import org.taskmanager.util.SessionManager;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AdminPanelControllerTest {

    @BeforeAll
    public static void initJFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            //123
        }
    }

    @Mock private UserDAO userDAO;
    @Mock private RoleDAO roleDAO;
    @Mock private TaskDAO taskDAO;
    @Mock private TextField usernameField;
    @Mock private TextField realNameField;
    @Mock private PasswordField passwordField;
    @Mock private ComboBox<Role> roleComboBox;
    @Mock private TableView<User> usersTable;
    @Mock private TableView.TableViewSelectionModel<User> selectionModel;
    @Mock private javafx.scene.control.TableColumn<org.taskmanager.model.User, String> roleColumn;
    @Mock private javafx.scene.control.TableColumn<org.taskmanager.model.User, Integer> idColumn;
    @Mock private javafx.scene.control.TableColumn<org.taskmanager.model.User, String> usernameColumn;
    @Mock private javafx.scene.control.TableColumn<org.taskmanager.model.User, String> realNameColumn;

    @InjectMocks
    @Spy
    private AdminPanelController controller;

    private MockedStatic<SessionManager> mockedSessionManager;

    @BeforeEach
    void setUp() {
        mockedSessionManager = mockStatic(SessionManager.class);
        lenient().doNothing().when(controller).showAlert(any(), anyString(), anyString());
    }

    @AfterEach
    void tearDown() {
        mockedSessionManager.close();
    }

    private User createMockUser(int id, String username) {
        User user = new User();
        user.setUserId(id);
        user.setUsername(username);
        user.setRealName("Test Name");
        Role role = new Role();
        role.setRoleName("DEVELOPER");
        user.setRole(role);
        return user;
    }

    @Test
    void onAddUserClicked_ShowsWarning_IfFieldsAreEmpty() {
        when(usernameField.getText()).thenReturn("");
        when(realNameField.getText()).thenReturn("");
        when(passwordField.getText()).thenReturn("");
        when(roleComboBox.getValue()).thenReturn(null);

        controller.onAddUserClicked(null);

        verify(controller).showAlert(eq(Alert.AlertType.WARNING), eq("Помилка"), eq("Заповніть усі поля!"));
        verify(userDAO, never()).save(any(User.class));
    }

    @Test
    void onAddUserClicked_ShowsError_IfUserAlreadyExists() {
        when(usernameField.getText()).thenReturn("existingUser");
        when(realNameField.getText()).thenReturn("Іван");
        when(passwordField.getText()).thenReturn("pass123");
        when(roleComboBox.getValue()).thenReturn(new Role());
        when(userDAO.findByUsername("existingUser")).thenReturn(new User());

        controller.onAddUserClicked(null);

        verify(controller).showAlert(eq(Alert.AlertType.ERROR), eq("Помилка"), eq("Користувач з таким логіном вже існує!"));
        verify(userDAO, never()).save(any(User.class));
    }

    @Test
    void onAddUserClicked_Success_SavesUserAndClearsFields() {
        when(usernameField.getText()).thenReturn("newUser");
        when(realNameField.getText()).thenReturn("Олексій");
        when(passwordField.getText()).thenReturn("securePass");
        when(roleComboBox.getValue()).thenReturn(new Role());
        when(userDAO.findByUsername("newUser")).thenReturn(null);
        when(userDAO.findAll()).thenReturn(new java.util.ArrayList<>());

        controller.onAddUserClicked(null);

        verify(userDAO, times(1)).save(any(User.class));
        verify(usernameField, times(1)).clear();
        verify(realNameField, times(1)).clear();
        verify(passwordField, times(1)).clear();
        verify(usersTable, times(1)).setItems(any());
    }

    @Test
    void onDeleteUserClicked_ShowsWarning_IfNoUserSelected() {
        when(usersTable.getSelectionModel()).thenReturn(selectionModel);
        when(selectionModel.getSelectedItem()).thenReturn(null); // Нічого не обрано

        controller.onDeleteUserClicked();

        verify(controller).showAlert(eq(Alert.AlertType.WARNING), eq("Увага"), eq("Будь ласка, оберіть користувача для видалення."));
        verify(userDAO, never()).delete(anyInt());
    }

    @Test
    void onDeleteUserClicked_ShowsError_IfTryingToDeleteSelf() {
        User loggedInAdmin = createMockUser(1, "admin");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(loggedInAdmin);

        when(usersTable.getSelectionModel()).thenReturn(selectionModel);
        when(selectionModel.getSelectedItem()).thenReturn(loggedInAdmin);

        controller.onDeleteUserClicked();

        verify(controller).showAlert(eq(Alert.AlertType.ERROR), eq("Відмова"), eq("Ви не можете видалити власний обліковий запис!"));
        verify(userDAO, never()).delete(anyInt());
    }

    @Test
    void onDeleteUserClicked_ShowsWarning_IfUserHasActiveTasks() {
        User loggedInAdmin = createMockUser(1, "admin");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(loggedInAdmin);

        User targetUser = createMockUser(5, "developer");

        when(usersTable.getSelectionModel()).thenReturn(selectionModel);
        when(selectionModel.getSelectedItem()).thenReturn(targetUser);
        when(taskDAO.hasTasksForUser(5)).thenReturn(true);

        controller.onDeleteUserClicked();

        verify(controller).showAlert(eq(Alert.AlertType.WARNING), eq("Неможливо видалити"), anyString());
        verify(userDAO, never()).delete(anyInt());
    }

    @Test
    void testInitialize() {
        javafx.scene.control.SingleSelectionModel<org.taskmanager.model.Role> mockSelectionModel = mock(javafx.scene.control.SingleSelectionModel.class);
        lenient().when(roleComboBox.getSelectionModel()).thenReturn(mockSelectionModel);

        when(roleDAO.findAll()).thenReturn(java.util.List.of(new org.taskmanager.model.Role()));
        when(userDAO.findAll()).thenReturn(java.util.List.of());

        // Викликаємо ініціалізацію
        controller.initialize(null, null);

        // Перевіряємо, чи таблиця і список отримали команди на заповнення
        verify(roleDAO, times(1)).findAll();
        verify(userDAO, times(1)).findAll();
        verify(roleComboBox, atLeastOnce()).setItems(any());
        verify(usersTable, atLeastOnce()).setItems(any());
    }
}