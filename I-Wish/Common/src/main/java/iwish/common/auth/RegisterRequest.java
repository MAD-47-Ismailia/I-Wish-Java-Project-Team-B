package iwish.common.auth;

import java.io.Serializable;
import java.util.Objects;

/**
 * Request payload for {@code AUTH_REGISTER}.
 */
public final class RegisterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String fullName;
    private final String email;
    private final String password;

    public RegisterRequest(String fullName, String email, String password) {
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.email = Objects.requireNonNull(email, "email");
        this.password = Objects.requireNonNull(password, "password");
    }

    public String getFullName() {
        return fullName;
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
        if (!(obj instanceof RegisterRequest other)) {
            return false;
        }
        return Objects.equals(fullName, other.fullName)
                && Objects.equals(email, other.email)
                && Objects.equals(password, other.password);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fullName, email, password);
    }

    @Override
    public String toString() {
        return "RegisterRequest[fullName=" + fullName
                + ", email=" + email
                + ", password=***]";
    }
}
