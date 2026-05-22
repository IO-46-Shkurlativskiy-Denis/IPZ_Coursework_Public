package org.taskmanager.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.dao.StatusDAO;
import org.taskmanager.dao.TaskDAO;
import org.taskmanager.model.Role;
import org.taskmanager.model.Status;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.util.SessionManager;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @Mock
    private TaskDAO taskDAO;

    @Mock
    private StatusDAO statusDAO;

    @InjectMocks
    private TaskService taskService;

    private MockedStatic<SessionManager> mockedSessionManager;

    @BeforeEach
    void setUp() {
        mockedSessionManager = mockStatic(SessionManager.class);
    }

    @AfterEach
    void tearDown() {
        mockedSessionManager.close();
    }

    // Допоміжний метод для швидкого створення користувачів
    private User createMockUser(int id, String roleName) {
        User user = new User();
        user.setUserId(id);
        Role role = new Role();
        role.setRoleName(roleName);
        user.setRole(role);
        return user;
    }

    @Test
    void createNewTask_ThrowsException_IfUserIsDeveloper() {
        User dev = createMockUser(1, "DEVELOPER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(dev);

        Task task = new Task();

        IllegalAccessException exception = assertThrows(IllegalAccessException.class,
                () -> taskService.createNewTask(task));
        assertEquals("У вас немає прав для створення нових завдань.", exception.getMessage());
    }

    @Test
    void createNewTask_ThrowsException_IfTitleIsEmpty() {
        User manager = createMockUser(1, "MANAGER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(manager);

        Task task = new Task();
        task.setTaskTitle("   ");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> taskService.createNewTask(task));
        assertEquals("Назва завдання не може бути порожньою.", exception.getMessage());
    }

    @Test
    void createNewTask_Success() throws Exception {
        User manager = createMockUser(1, "MANAGER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(manager);

        Task task = new Task();
        task.setTaskTitle("Важливе завдання");
        task.setDeadline(LocalDate.now().plusDays(5));

        Status todoStatus = new Status();
        todoStatus.setStatusName("TODO");
        when(statusDAO.findAll()).thenReturn(List.of(todoStatus));

        taskService.createNewTask(task);

        assertEquals(todoStatus, task.getStatus());
        assertEquals(manager, task.getCreator());
        verify(taskDAO, times(1)).save(task);
    }

    @Test
    void changeTaskStatus_ThrowsException_IfUserHasNoRights() {
        User currentUser = createMockUser(1, "DEVELOPER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(currentUser);

        User creator = createMockUser(2, "MANAGER");
        User assignee = createMockUser(3, "DEVELOPER");

        Task task = new Task();
        task.setCreator(creator);
        task.setAssignee(assignee);

        IllegalAccessException exception = assertThrows(IllegalAccessException.class,
                () -> taskService.changeTaskStatus(task, new Status()));
        assertEquals("У вас немає прав для зміни статусу цього завдання.", exception.getMessage());
    }

    @Test
    void changeTaskStatus_Success_IfUserIsAssignee() throws IllegalAccessException {
        User currentUser = createMockUser(1, "DEVELOPER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(currentUser);

        Task task = new Task();
        task.setAssignee(currentUser); // Поточний користувач є виконавцем
        task.setCreator(createMockUser(2, "MANAGER"));

        Status newStatus = new Status();
        newStatus.setStatusName("IN_PROGRESS");

        taskService.changeTaskStatus(task, newStatus);

        assertEquals(newStatus, task.getStatus());
        verify(taskDAO, times(1)).update(task);
    }

    @Test
    void deleteTask_Success_IfUserIsManager() throws IllegalAccessException {
        User manager = createMockUser(1, "MANAGER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(manager);

        Task task = new Task();
        task.setCreator(createMockUser(2, "DEVELOPER"));

        when(taskDAO.findById(10)).thenReturn(task);

        taskService.deleteTask(10);

        verify(taskDAO, times(1)).delete(10);
    }

    @Test
    void deleteTask_ThrowsException_IfUserIsObserver() {
        User observer = createMockUser(1, "OBSERVER");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(observer);

        Task task = new Task();
        task.setCreator(createMockUser(2, "MANAGER"));

        when(taskDAO.findById(10)).thenReturn(task);

        assertThrows(IllegalAccessException.class, () -> taskService.deleteTask(10));
    }

    @Test
    void updateTaskAssignee_Success_IfAdmin() throws IllegalAccessException {
        User admin = createMockUser(1, "ADMIN");
        mockedSessionManager.when(SessionManager::getCurrentUser).thenReturn(admin);

        Task task = new Task();
        taskService.updateTaskAssignee(task);

        verify(taskDAO, times(1)).update(task);
    }
}