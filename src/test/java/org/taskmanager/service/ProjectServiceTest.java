package org.taskmanager.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.dao.ProjectDAO;
import org.taskmanager.model.Project;
import org.taskmanager.model.Role;
import org.taskmanager.model.User;
import org.taskmanager.util.SessionManager;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProjectServiceTest {

    @Mock
    private ProjectDAO projectDAO;

    @InjectMocks
    private ProjectService projectService;

    private User managerUser;
    private User developerUser;

    @BeforeEach
    public void setUp() {
        Role managerRole = new Role();
        managerRole.setRoleName("MANAGER");

        Role developerRole = new Role();
        developerRole.setRoleName("DEVELOPER");

        managerUser = new User();
        managerUser.setUserId(1);
        managerUser.setRole(managerRole);

        developerUser = new User();
        developerUser.setUserId(2);
        developerUser.setRole(developerRole);
    }

    @AfterEach
    public void tearDown() {
        SessionManager.setCurrentUser(null);
    }

    @Test
    public void testCreateProject_Success_WhenManager() throws Exception {
        SessionManager.setCurrentUser(managerUser);

        Project project = new Project();
        project.setProjectTitle("Новий тестовий проєкт");

        projectService.createProject(project);

        assertEquals(managerUser, project.getCreator());
        verify(projectDAO, times(1)).save(project);
    }

    @Test
    public void testCreateProject_ThrowsException_WhenDeveloper() {
        SessionManager.setCurrentUser(developerUser);

        Project project = new Project();
        project.setProjectTitle("Новий проєкт");

        IllegalAccessException exception = assertThrows(IllegalAccessException.class, () -> {
            projectService.createProject(project);
        });

        assertEquals("Тільки Менеджер або Адміністратор може створювати проєкти.", exception.getMessage());

        verify(projectDAO, never()).save(any(Project.class));
    }

    @Test
    public void testCreateProject_ThrowsException_WhenTitleIsEmpty() {
        SessionManager.setCurrentUser(managerUser);

        Project project = new Project();
        project.setProjectTitle("   "); // Порожня назва (пробіли)

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            projectService.createProject(project);
        });

        assertEquals("Назва проекту обов'язкова.", exception.getMessage());
        verify(projectDAO, never()).save(any(Project.class));
    }

    @Test
    public void testGetAllProjects_ReturnsList() {
        List<Project> mockProjects = Arrays.asList(new Project(), new Project());

        when(projectDAO.findAll()).thenReturn(mockProjects);

        List<Project> result = projectService.getAllProjects();

        assertEquals(2, result.size());
        verify(projectDAO, times(1)).findAll();
    }

    @Test
    public void testDeleteProject_Success_WhenManager() {
        SessionManager.setCurrentUser(managerUser);

        when(projectDAO.delete(10)).thenReturn(true);

        assertDoesNotThrow(() -> {
            projectService.deleteProject(10);
        });

        verify(projectDAO, times(1)).delete(10);
    }

    @Test
    public void testDeleteProject_ThrowsException_WhenDeveloper() {
        SessionManager.setCurrentUser(developerUser);

        IllegalAccessException exception = assertThrows(IllegalAccessException.class, () -> {
            projectService.deleteProject(10);
        });

        assertEquals("Тільки Менеджер або Адміністратор може видаляти проєкти.", exception.getMessage());
        verify(projectDAO, never()).delete(anyInt());
    }

    @Test
    public void testDeleteProject_ThrowsException_WhenDaoFails() {
        SessionManager.setCurrentUser(managerUser);

        when(projectDAO.delete(10)).thenReturn(false);

        Exception exception = assertThrows(Exception.class, () -> {
            projectService.deleteProject(10);
        });

        assertEquals("Неможливо видалити проєкт. Спершу видаліть усі завдання з нього.", exception.getMessage());
    }
}