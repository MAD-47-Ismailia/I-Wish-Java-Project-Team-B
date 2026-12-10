package iwish.common.auth;

import java.io.Serializable;
import java.util.Objects;

public final class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int id;
    private final String fullName;
    private final String email;

    public User(int id, String fullName, String email) {
        this.id = id;
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.email = Objects.requireNonNull(email, "email");
    }

    public int getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof User other)) {
            return false;
        }
        return id == other.id
                && Objects.equals(fullName, other.fullName)
                && Objects.equals(email, other.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fullName, email);
    }

    @Override
    public String toString() {
        return "User[id=" + id
                + ", fullName=" + fullName
                + ", email=" + email + "]";
    }
}
