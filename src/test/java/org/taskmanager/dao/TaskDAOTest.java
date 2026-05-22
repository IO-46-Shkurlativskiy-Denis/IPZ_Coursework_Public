package org.taskmanager.dao;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.model.Task;
import org.taskmanager.util.HibernateUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskDAOTest {

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private Query<Task> taskQuery;
    @Mock private Query<Long> countQuery;

    @InjectMocks
    private TaskDAO taskDAO;

    private MockedStatic<HibernateUtil> mockedHibernateUtil;
    private Task testTask;

    @BeforeEach
    void setUp() {
        mockedHibernateUtil = mockStatic(HibernateUtil.class);
        mockedHibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);

        lenient().when(sessionFactory.openSession()).thenReturn(session);
        lenient().when(session.beginTransaction()).thenReturn(transaction);

        testTask = new Task();
        testTask.setTaskId(10);
        testTask.setTaskTitle("Зробити тести");
    }

    @AfterEach
    void tearDown() {
        mockedHibernateUtil.close();
    }

    @Test
    void testSave_Success() {
        taskDAO.save(testTask);
        verify(session, times(1)).persist(any(Task.class));
        verify(transaction, times(1)).commit();
    }

    @Test
    void testUpdate_Success() {
        taskDAO.update(testTask);
        verify(session, times(1)).merge(testTask);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindTasksByProjectId() {
        when(session.createQuery(anyString(), eq(Task.class))).thenReturn(taskQuery);
        when(taskQuery.setParameter(anyString(), any())).thenReturn(taskQuery);
        when(taskQuery.list()).thenReturn(List.of(testTask));

        List<Task> tasks = taskDAO.findTasksByProjectId(99);

        assertEquals(1, tasks.size());
        assertEquals(10, tasks.get(0).getTaskId());
    }

    @Test
    void testHasTasksForUser_ReturnsTrue_WhenTasksExist() {
        when(session.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
        when(countQuery.uniqueResult()).thenReturn(5L);

        boolean hasTasks = taskDAO.hasTasksForUser(1);
        assertTrue(hasTasks, "Метод має повернути true, якщо завдань більше нуля");
    }

    @Test
    void testHasTasksForUser_ReturnsFalse_WhenNoTasks() {
        when(session.createQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
        when(countQuery.uniqueResult()).thenReturn(0L);

        boolean hasTasks = taskDAO.hasTasksForUser(1);
        assertFalse(hasTasks);
    }

    @Test
    void testDelete_Success() {
        when(session.get(Task.class, 10)).thenReturn(testTask);
        taskDAO.delete(10);

        verify(session, times(1)).remove(testTask);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindById() {
        when(session.get(Task.class, 1)).thenReturn(testTask);

        Task found = taskDAO.findById(1);

        assertNotNull(found);
    }

    @Test
    void testUpdate() {
        taskDAO.update(testTask); // Або updateTask(testTask)

        verify(session, times(1)).merge(testTask);
        verify(transaction, times(1)).commit();
    }
}