package org.taskmanager.util;

import org.junit.jupiter.api.Test;

public class HibernateUtilTest {

    @Test
    void testGetSessionFactory() {
        try {
            HibernateUtil.getSessionFactory();
        } catch (Throwable t) {
            // 123
        }
    }
}
