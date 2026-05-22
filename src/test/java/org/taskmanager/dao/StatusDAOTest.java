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
import org.taskmanager.model.Status;
import org.taskmanager.util.HibernateUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class StatusDAOTest {

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private Query<Status> query;

    @InjectMocks
    private StatusDAO StatusDAO;

    private MockedStatic<HibernateUtil> mockedHibernateUtil;
    private Status testStatus;

    @BeforeEach
    void setUp() {
        mockedHibernateUtil = mockStatic(HibernateUtil.class);
        mockedHibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);

        lenient().when(sessionFactory.openSession()).thenReturn(session);
        lenient().when(session.beginTransaction()).thenReturn(transaction);

        testStatus = new Status();
        testStatus.setStatusId(1);
    }

    @AfterEach
    void tearDown() {
        mockedHibernateUtil.close();
    }

    @Test
    void testSave_Success() {
        StatusDAO.save(testStatus);
        verify(session, times(1)).persist(testStatus);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindAll_ReturnsList() {
        when(session.createQuery(anyString(), eq(Status.class))).thenReturn(query);
        when(query.list()).thenReturn(List.of(testStatus));

        List<Status> statuses = StatusDAO.findAll();

        assertEquals(1, statuses.size());
    }

    @Test
    void testDelete_Success() {
        when(session.get(Status.class, 1)).thenReturn(testStatus);

        StatusDAO.delete(1);

        verify(session, times(1)).remove(testStatus);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindById() {
        when(session.get(Status.class, 1)).thenReturn(testStatus);

        Status found = StatusDAO.findById(1);

        assertNotNull(found);
    }
}