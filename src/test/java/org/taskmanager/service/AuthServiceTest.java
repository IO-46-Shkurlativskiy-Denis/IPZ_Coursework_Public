package org.taskmanager.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.User;
import org.mindrot.jbcrypt.BCrypt;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {
    @Mock
    private UserDAO userDAO;

    @InjectMocks
    private AuthService authService;
    private User testUser;

    @BeforeEach
    public void setUp() {
        testUser = new User();
        testUser.setUsername("Admin");
        String hash = BCrypt.hashpw("AdminPassword", BCrypt.gensalt());
        testUser.setPasswordHash(hash);
    }

    @Test
    public void testLoginSuccess() {
        when(userDAO.findByUsername("Admin")).thenReturn(testUser);

        boolean result = authService.login("Admin", "AdminPassword");
        assertTrue(result, "Авторизація має бути успішною для правильного пароля");
    }

    @Test
    public void testLoginFailureWrongPassword() {
        when(userDAO.findByUsername("Admin")).thenReturn(testUser);

        boolean result = authService.login("Admin", "wrongPassword");
        assertFalse(result, "Авторизація має провалитися через невірний пароль");
    }

    @Test
    public void testLoginFailureUserNotFound() {
        when(userDAO.findByUsername("unknown")).thenReturn(null);

        boolean result = authService.login("unknown", "anyPassword");
        assertFalse(result, "Авторизація має провалитися, якщо користувача не існує");
    }
}
