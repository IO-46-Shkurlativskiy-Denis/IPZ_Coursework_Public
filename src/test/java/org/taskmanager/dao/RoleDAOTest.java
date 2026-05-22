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
import org.taskmanager.model.Role;
import org.taskmanager.util.HibernateUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RoleDAOTest {

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private Query<Role> query;

    @InjectMocks
    private RoleDAO RoleDAO;

    private MockedStatic<HibernateUtil> mockedHibernateUtil;
    private Role testRole;

    @BeforeEach
    void setUp() {
        mockedHibernateUtil = mockStatic(HibernateUtil.class);
        mockedHibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);

        lenient().when(sessionFactory.openSession()).thenReturn(session);
        lenient().when(session.beginTransaction()).thenReturn(transaction);

        testRole = new Role();
        testRole.setRoleId(1);
    }

    @AfterEach
    void tearDown() {
        mockedHibernateUtil.close();
    }

    @Test
    void testSave_Success() {
        RoleDAO.save(testRole);

        verify(session, times(1)).persist(testRole);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindAll_ReturnsList() {
        when(session.createQuery(anyString(), eq(Role.class))).thenReturn(query);
        when(query.list()).thenReturn(List.of(testRole));

        List<Role> roles = RoleDAO.findAll();
        assertEquals(1, roles.size());
    }

    @Test
    void testDelete_Success() {
        when(session.get(Role.class, 1)).thenReturn(testRole);

        RoleDAO.delete(1);

        verify(session, times(1)).remove(testRole);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindById() {
        when(session.get(Role.class, 1)).thenReturn(testRole);

        Role found = RoleDAO.findById(1);

        assertNotNull(found);
    }
}