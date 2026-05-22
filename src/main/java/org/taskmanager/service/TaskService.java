package org.taskmanager.service;

import org.taskmanager.dao.StatusDAO;
import org.taskmanager.dao.TaskDAO;
import org.taskmanager.model.Status;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.util.SessionManager;

import java.time.LocalDate;
import java.util.List;

public class TaskService {
    private TaskDAO taskDAO = new TaskDAO();;
    StatusDAO statusDAO = new StatusDAO();

    public TaskService() {
        }

    public void createNewTask(Task task) throws Exception {
        User currentUser = SessionManager.getCurrentUser();
        String roleName = currentUser.getRole().getRoleName();

        if (roleName.equals("DEVELOPER") || roleName.equals("OBSERVER")) {
            throw new IllegalAccessException("У вас немає прав для створення нових завдань.");
        }

        if (task.getTaskTitle() == null || task.getTaskTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("Назва завдання не може бути порожньою.");
        }

        if (task.getDeadline() != null && task.getDeadline().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Дедлайн не може бути в минулому часі.");
        }

        task.setCreator(SessionManager.getCurrentUser());

        if (task.getStatus() == null) {
            Status todoStatus = statusDAO.findAll().stream()
                    .filter(s -> s.getStatusName().equals("TODO"))
                    .findFirst()
                    .orElseThrow(() -> new Exception("Критична помилка: Статус 'TODO' не знайдено у базі даних!"));

            task.setStatus(todoStatus);
        }

        taskDAO.save(task);
    }

    public void changeTaskStatus(Task task, Status newStatus) throws IllegalAccessException {
        User currentUser = SessionManager.getCurrentUser();

        boolean isAssignee = task.getAssignee().getUserId() == currentUser.getUserId();
        boolean isCreator = task.getCreator().getUserId() == currentUser.getUserId();
        boolean isAdmin = currentUser.getRole().getRoleName().equals("ADMIN");

        if (!isAssignee && !isCreator && !isAdmin) {
            throw new IllegalAccessException("У вас немає прав для зміни статусу цього завдання.");
        }

        task.setStatus(newStatus);
        taskDAO.update(task);
    }

    public void updateTaskStatusByName(int taskId, String newStatusName) {
        try {
            Task task = taskDAO.findById(taskId);
            Status newStatus = new StatusDAO().findByName(newStatusName);

            if (task != null && newStatus != null) {
                changeTaskStatus(task, newStatus);
            }
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    public List<Task> getTasksByProjectId(int projectId) {
        return taskDAO.findTasksByProjectId(projectId);
    }

    public void deleteTask(int taskId) throws IllegalAccessException {
        Task task = taskDAO.findById(taskId);
        if (task == null) return;

        User currentUser = SessionManager.getCurrentUser();
        String roleName = currentUser.getRole().getRoleName();

        boolean isManagerOrAdmin = roleName.equals("MANAGER") || roleName.equals("ADMIN");
        boolean isCreator = task.getCreator().getUserId() == currentUser.getUserId();

        if (!isManagerOrAdmin && !isCreator) {
            throw new IllegalAccessException("У вас немає прав для видалення цього завдання.");
        }

        taskDAO.delete(taskId);
    }

    public void updateTaskAssignee(Task task) throws IllegalAccessException {
        User currentUser = SessionManager.getCurrentUser();
        String roleName = currentUser.getRole().getRoleName();

        if (!roleName.equals("MANAGER") && !roleName.equals("ADMIN")) {
            throw new IllegalAccessException("У вас немає прав для зміни виконавця цього завдання.");
        }

        taskDAO.update(task);
    }
}
