package org.example.app.rbac.app;

import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PasswordService {
    private static final int BCRYPT_COST = 12;

    public String hash(String password) {
        return BcryptUtil.bcryptHash(password, BCRYPT_COST);
    }

    public boolean matches(String password, String hash) {
        return BcryptUtil.matches(password, hash);
    }
}

