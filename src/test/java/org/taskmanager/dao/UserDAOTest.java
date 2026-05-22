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
import org.taskmanager.model.User;
import org.taskmanager.util.HibernateUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserDAOTest {

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private Query<User> query;

    @InjectMocks
    private UserDAO userDAO;

    private MockedStatic<HibernateUtil> mockedHibernateUtil;
    private User testUser;

    @BeforeEach
    void setUp() {
        mockedHibernateUtil = mockStatic(HibernateUtil.class);
        mockedHibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);

        lenient().when(sessionFactory.openSession()).thenReturn(session);
        lenient().when(session.beginTransaction()).thenReturn(transaction);

        testUser = new User();
        testUser.setUserId(1);
        testUser.setUsername("testAdmin");
    }

    @AfterEach
    void tearDown() {
        mockedHibernateUtil.close();
    }

    @Test
    void testSave_Success() {
        userDAO.save(testUser);

        verify(session, times(1)).persist(testUser);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testSave_Rollbacks_OnException() {
        doThrow(new RuntimeException("Помилка БД")).when(session).persist(any(User.class));

        lenient().when(transaction.isActive()).thenReturn(true);

        userDAO.save(testUser);

        verify(transaction, times(1)).rollback();
    }

    @Test
    void testFindByUsername_ReturnsUser() {
        when(session.createQuery(anyString(), eq(User.class))).thenReturn(query);
        when(query.setParameter(eq("username"), anyString())).thenReturn(query);

        when(query.uniqueResult()).thenReturn(testUser);

        User foundUser = userDAO.findByUsername("testAdmin");

        assertNotNull(foundUser);
        assertEquals("testAdmin", foundUser.getUsername());
    }

    @Test
    void testFindAll_ReturnsList() {
        when(session.createQuery(anyString(), eq(User.class))).thenReturn(query);
        when(query.list()).thenReturn(List.of(testUser, new User()));

        List<User> users = userDAO.findAll();

        assertEquals(2, users.size());
    }

    @Test
    void testDelete_Success() {
        when(session.get(User.class, 1)).thenReturn(testUser);

        userDAO.delete(1);

        verify(session, times(1)).remove(testUser);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindById() {
        when(session.get(User.class, 1)).thenReturn(testUser);

        User found = userDAO.findById(1);

        assertNotNull(found);
    }

    @Test
    void testUpdate() {
        userDAO.update(testUser); // Або updateUser(testUser)

        verify(session, times(1)).merge(testUser);
        verify(transaction, times(1)).commit();
    }
}