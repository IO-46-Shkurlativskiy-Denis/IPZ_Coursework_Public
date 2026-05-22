package org.taskmanager.dao;

import org.taskmanager.model.Status;
import org.taskmanager.util.HibernateUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.query.Query;

import java.util.List;

public class StatusDAO {

    public void save(Status status) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            session.persist(status);
            transaction.commit();
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            e.printStackTrace();
        }
    }

    public Status findById(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.get(Status.class, id);
        }
    }

    public List<Status> findAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            return session.createQuery("from Status", Status.class).list();
        }
    }

    public boolean delete(int id) {
        Transaction transaction = null;
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            transaction = session.beginTransaction();
            Status status = session.get(Status.class, id);
            if (status != null) {
                session.remove(status);
            }
            transaction.commit();
            return true;
        } catch (Exception e) {
            if (transaction != null) transaction.rollback();
            System.err.println("Помилка видалення: цей статус зараз призначений одному або кільком завданням.");
            return false;
        }
    }

    public Status findByName(String statusName) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            String hql = "from Status s where s.statusName = :name";
            Query<Status> query = session.createQuery(hql, Status.class);
            query.setParameter("name", statusName);
            return query.uniqueResult();
        }
    }
}