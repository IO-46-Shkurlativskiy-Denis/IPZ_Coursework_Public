package org.taskmanager.service;

import org.taskmanager.dao.UserDAO;
import org.taskmanager.model.User;
import org.taskmanager.util.SessionManager;
import org.mindrot.jbcrypt.BCrypt;

public class AuthService {
    private UserDAO userDAO = new UserDAO();;

    public boolean login(String username, String rawPassword) {
        User user = userDAO.findByUsername(username);

        if (user == null) {
            return false;
        }

        boolean passwordMatches = false;
        passwordMatches = BCrypt.checkpw(rawPassword, user.getPasswordHash());

        if (passwordMatches) {
            SessionManager.setCurrentUser(user);
            return true;
        }

        return false;
    }

}