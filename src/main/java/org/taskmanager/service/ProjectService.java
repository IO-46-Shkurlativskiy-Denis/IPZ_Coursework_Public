package org.taskmanager.service;

import org.taskmanager.dao.ProjectDAO;
import org.taskmanager.model.Project;
import org.taskmanager.model.User;
import org.taskmanager.util.SessionManager;

import java.util.List;

public class ProjectService {
    private ProjectDAO projectDAO;

    public ProjectService() {
        this.projectDAO = new ProjectDAO();
    }

    public void createProject(Project project) throws IllegalAccessException, IllegalArgumentException {
        User currentUser = SessionManager.getCurrentUser();
        String roleName = currentUser.getRole().getRoleName();

        if (roleName.equals("DEVELOPER") || roleName.equals("OBSERVER")) {
            throw new IllegalAccessException("Тільки Менеджер або Адміністратор може створювати проєкти.");
        }

        if (project.getProjectTitle() == null || project.getProjectTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Назва проекту обов'язкова.");
        }

        project.setCreator(SessionManager.getCurrentUser());

        projectDAO.save(project);
    }

    public List<Project> getAllProjects() {
        return projectDAO.findAll();
    }

    public void deleteProject(int projectId) throws Exception {
        User currentUser = SessionManager.getCurrentUser();
        String roleName = currentUser.getRole().getRoleName();

        if (!roleName.equals("MANAGER") && !roleName.equals("ADMIN")) {
            throw new IllegalAccessException("Тільки Менеджер або Адміністратор може видаляти проєкти.");
        }

        boolean success = projectDAO.delete(projectId);
        if (!success) {
            throw new Exception("Неможливо видалити проєкт. Спершу видаліть усі завдання з нього.");
        }
    }
}