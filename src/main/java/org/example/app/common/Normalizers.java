package org.example.app.common;

import java.util.Locale;

public class Normalizers {
    private Normalizers() {
    }

    public static String email(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
