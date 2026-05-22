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
import org.taskmanager.model.Project;
import org.taskmanager.util.HibernateUtil;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProjectDAOTest {

    @Mock private SessionFactory sessionFactory;
    @Mock private Session session;
    @Mock private Transaction transaction;
    @Mock private Query<Project> query;

    @InjectMocks
    private ProjectDAO projectDAO;

    private MockedStatic<HibernateUtil> mockedHibernateUtil;
    private Project testProject;

    @BeforeEach
    void setUp() {
        mockedHibernateUtil = mockStatic(HibernateUtil.class);
        mockedHibernateUtil.when(HibernateUtil::getSessionFactory).thenReturn(sessionFactory);

        lenient().when(sessionFactory.openSession()).thenReturn(session);
        lenient().when(session.beginTransaction()).thenReturn(transaction);

        testProject = new Project();
        testProject.setProjectId(1);
        testProject.setProjectTitle("Тестовий проєкт");
    }

    @AfterEach
    void tearDown() {
        mockedHibernateUtil.close();
    }

    @Test
    void testSave_Success() {
        projectDAO.save(testProject);
        verify(session, times(1)).persist(testProject);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindAll_ReturnsList() {
        when(session.createQuery(anyString(), eq(Project.class))).thenReturn(query);
        when(query.list()).thenReturn(List.of(testProject));

        List<Project> projects = projectDAO.findAll();

        assertEquals(1, projects.size());
        assertEquals("Тестовий проєкт", projects.get(0).getProjectTitle());
    }

    @Test
    void testDelete_Success() {
        when(session.get(Project.class, 1)).thenReturn(testProject);
        projectDAO.delete(1);

        verify(session, times(1)).remove(testProject);
        verify(transaction, times(1)).commit();
    }

    @Test
    void testFindById() {
        when(session.get(Project.class, 1)).thenReturn(testProject);

        Project found = projectDAO.findById(1);

        assertNotNull(found);
    }

    @Test
    void testUpdate() {
        projectDAO.update(testProject); // Або updateProject(testProject)

        verify(session, times(1)).merge(testProject);
        verify(transaction, times(1)).commit();
    }
}