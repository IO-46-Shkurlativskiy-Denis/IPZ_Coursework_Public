package org.taskmanager.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.service.AuthService;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class LoginControllerTest {

    @BeforeAll
    public static void initJFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // 123
        }
    }

    @Mock private TextField usernameField;
    @Mock private PasswordField passwordField;
    @Mock private Label errorLabel;
    @Mock private AuthService authService;

    @InjectMocks
    @Spy
    private LoginController controller;

    @BeforeEach
    void setUp() {
        lenient().doNothing().when(controller).loadDashboard(any());
    }

    @Test
    void onLoginButtonClicked_ShowsError_WhenFieldsAreEmpty() {
        when(usernameField.getText()).thenReturn("   ");
        when(passwordField.getText()).thenReturn("");

        controller.onLoginButtonClicked(null);

        verify(errorLabel).setText("Будь ласка, заповніть усі поля.");
        verify(errorLabel).setVisible(true);
        verify(authService, never()).login(anyString(), anyString());
    }

    @Test
    void onLoginButtonClicked_ShowsError_WhenCredentialsAreInvalid() {
        when(usernameField.getText()).thenReturn("wrongUser");
        when(passwordField.getText()).thenReturn("wrongPass");
        when(authService.login("wrongUser", "wrongPass")).thenReturn(false);

        controller.onLoginButtonClicked(null);

        verify(errorLabel).setText("Невірний логін або пароль.");
        verify(errorLabel).setVisible(true);
        verify(controller, never()).loadDashboard(any());
    }

    @Test
    void onLoginButtonClicked_LoadsDashboard_WhenCredentialsAreValid() {
        when(usernameField.getText()).thenReturn("admin");
        when(passwordField.getText()).thenReturn("superSecret123");

        when(authService.login("admin", "superSecret123")).thenReturn(true);

        controller.onLoginButtonClicked(null);

        verify(errorLabel, atLeastOnce()).setVisible(false);
        verify(controller, times(1)).loadDashboard(any());
    }
}