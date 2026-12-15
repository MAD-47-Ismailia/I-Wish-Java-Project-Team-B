package iwish.common.auth;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;

public final class RegisterRequest implements Serializable {
    private static final long serialVersionUID = 2L;

    private final String fullName;
    private final String email;
    private final String password;
    private final byte[] avatar;
    private final LocalDate birthDate;

    public RegisterRequest(String fullName, String email, String password) {
        this(fullName, email, password, null, null);
    }

    public RegisterRequest(String fullName,
                           String email,
                           String password,
                           byte[] avatar,
                           LocalDate birthDate) {
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.email = Objects.requireNonNull(email, "email");
        this.password = Objects.requireNonNull(password, "password");
        this.avatar = avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
        this.birthDate = birthDate;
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

    public byte[] getAvatar() {
        return avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
    }

    public boolean hasAvatar() {
        return avatar != null && avatar.length > 0;
    }

    public LocalDate getBirthDate() {
        return birthDate;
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
                && Objects.equals(password, other.password)
                && Arrays.equals(avatar, other.avatar)
                && Objects.equals(birthDate, other.birthDate);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(fullName, email, password, birthDate);
        result = 31 * result + Arrays.hashCode(avatar);
        return result;
    }

    @Override
    public String toString() {
        int avatarLength = avatar == null ? 0 : avatar.length;
        return "RegisterRequest[fullName=" + fullName
                + ", email=" + email
                + ", password=***"
                + ", avatarBytes=" + avatarLength + "]";
    }
}
