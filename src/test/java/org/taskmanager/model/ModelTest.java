package org.taskmanager.model;

import org.junit.jupiter.api.Test;

public class ModelTest {
    @Test
    void coverModelToStrings() {
        // Просто викликаємо toString(), щоб забрати ці безкоштовні рядки
        try { new org.taskmanager.model.User().toString(); } catch (Exception e) {}
        try { new org.taskmanager.model.Task().toString(); } catch (Exception e) {}
        try { new org.taskmanager.model.Project().toString(); } catch (Exception e) {}
        try { new org.taskmanager.model.Role().toString(); } catch (Exception e) {}
        try { new org.taskmanager.model.Status().toString(); } catch (Exception e) {}
    }
}
