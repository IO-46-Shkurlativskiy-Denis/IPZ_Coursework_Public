package org.taskmanager.dao;

import org.taskmanager.model.Project;
import org.taskmanager.model.Status;
import org.taskmanager.model.Task;
import org.taskmanager.model.User;
import org.taskmanager.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class TaskDAO {

    public void save(Task task) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Task cleanTask = new Task();
            cleanTask.setTaskTitle(task.getTaskTitle());
            cleanTask.setDescription(task.getDescription());
            cleanTask.setPriority(task.getPriority());
            cleanTask.setDeadline(task.getDeadline());

            if (task.getAssignee() != null) {
                cleanTask.setAssignee(session.get(User.class, task.getAssignee().getUserId()));
            }
            if (task.getCreator() != null) {
                cleanTask.setCreator(session.get(User.class, task.getCreator().getUserId()));
            }
            if (task.getStatus() != null) {
                cleanTask.setStatus(session.get(Status.class, task.getStatus().getStatusId()));
            }
            if (task.getProject() != null) {
                cleanTask.setProject(session.get(Project.class, task.getProject().getProjectId()));
            }

            session.persist(cleanTask);

            session.flush();

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }

            e.printStackTrace();
        }
    }

    public Task findById(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Task.class, id);
        }
    }

    public List<Task> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Task", Task.class).list();
        }
    }

    public void update(Task task) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            session.merge(task);

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null && transaction.isActive()) {
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }


    public void delete(int id) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();

            Task task = session.get(Task.class, id);
            if (task != null) {
                session.remove(task);
            }

            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) {
                transaction.rollback();
            }
            e.printStackTrace();
        }
    }

    public List<Task> findTasksByProjectId(int projectId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {

            String hql = "from Task t " +
                    "left join fetch t.assignee " +
                    "left join fetch t.creator " +
                    "left join fetch t.status " +
                    "where t.project.projectId = :projectId";

            Query<Task> query = session.createQuery(hql, Task.class);
            query.setParameter("projectId", projectId);

            return query.list();
        }
    }

    public boolean hasTasksForUser(int userId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "select count(t) from Task t where t.assignee.userId = :id or t.creator.userId = :id";
            Long count = session.createQuery(hql, Long.class)
                    .setParameter("id", userId)
                    .uniqueResult();

            return count != null && count > 0;
        } catch (Exception e) {
            return true;
        }
    }
}