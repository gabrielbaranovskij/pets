package coursework.courseworkprif.utils;

import at.favre.lib.crypto.bcrypt.BCrypt;

public final class PasswordUtils {

    private static final int COST = 10;

    private PasswordUtils() {
    }

    public static String hash(String password) {
        return BCrypt.withDefaults().hashToString(COST, password.toCharArray());
    }

    public static boolean verify(String password, String hash) {
        return hash != null && BCrypt.verifyer().verify(password.toCharArray(), hash).verified;
    }
}
