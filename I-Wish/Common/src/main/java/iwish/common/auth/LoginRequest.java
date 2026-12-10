package iwish.common.auth;

import java.io.Serializable;
import java.util.Objects;

/**
 * Request payload for {@code AUTH_LOGIN}.
 */
public final class LoginRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String email;
    private final String password;

    public LoginRequest(String email, String password) {
        this.email = Objects.requireNonNull(email, "email");
        this.password = Objects.requireNonNull(password, "password");
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof LoginRequest other)) {
            return false;
        }
        return Objects.equals(email, other.email)
                && Objects.equals(password, other.password);
    }

    @Override
    public int hashCode() {
        return Objects.hash(email, password);
    }

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
