package org.taskmanager.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.model.Project;
import org.taskmanager.service.ProjectService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProjectDialogControllerTest {

    @BeforeAll
    public static void initJFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // 123
        }
    }

    @Mock private TextField projectTitleField;
    @Mock private TextArea projectDescriptionArea;
    @Mock private ProjectService projectService;
    @Mock private ActionEvent mockEvent;

    @InjectMocks
    @Spy
    private ProjectDialogController controller;

    @BeforeEach
    void setUp() {
        lenient().doNothing().when(controller).closeWindow(any());
    }

    @Test
    void onSaveClicked_ReturnsEarly_IfTitleIsEmpty() throws Exception {
        when(projectTitleField.getText()).thenReturn("   ");
        when(projectDescriptionArea.getText()).thenReturn("Якийсь опис");

        controller.onSaveClicked(mockEvent);

        verify(projectService, never()).createProject(any(Project.class));
        verify(controller, never()).closeWindow(any());
    }

    @Test
    void onSaveClicked_Success_CreatesProjectAndClosesWindow() throws Exception {
        when(projectTitleField.getText()).thenReturn("Новий супер-проєкт");
        when(projectDescriptionArea.getText()).thenReturn("Опис проєкту");

        controller.onSaveClicked(mockEvent);

        ArgumentCaptor<Project> projectCaptor = ArgumentCaptor.forClass(Project.class);
        verify(projectService, times(1)).createProject(projectCaptor.capture());

        Project capturedProject = projectCaptor.getValue();
        assertEquals("Новий супер-проєкт", capturedProject.getProjectTitle());
        assertEquals("Опис проєкту", capturedProject.getDescription());

        verify(controller, times(1)).closeWindow(mockEvent);
    }

    @Test
    void onSaveClicked_HandlesException_WhenServiceThrowsError() throws Exception {
        when(projectTitleField.getText()).thenReturn("Проєкт з помилкою");
        when(projectDescriptionArea.getText()).thenReturn("");

        doThrow(new RuntimeException("Помилка БД")).when(projectService).createProject(any(Project.class));

        controller.onSaveClicked(mockEvent);

        verify(controller, never()).closeWindow(any());
    }

    @Test
    void onCancelClicked_ClosesWindow() {
        controller.onCancelClicked(mockEvent);

        verify(controller, times(1)).closeWindow(mockEvent);

        try {
            verify(projectService, never()).createProject(any());
        } catch (Exception e) {
            // 123
        }
    }
}