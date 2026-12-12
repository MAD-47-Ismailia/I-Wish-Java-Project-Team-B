package iwish.common.auth;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;

public final class User implements Serializable {

    private static final long serialVersionUID = 2L;

    private final int id;
    private final String fullName;
    private final String email;
    private final byte[] avatar;
    private final LocalDate birthDate;

    public User(int id, String fullName, String email) {
        this(id, fullName, email, null, null);
    }

    public User(int id, String fullName, String email, byte[] avatar, LocalDate birthDate) {
        this.id = id;
        this.fullName = Objects.requireNonNull(fullName, "fullName");
        this.email = Objects.requireNonNull(email, "email");
        this.avatar = avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
        this.birthDate = birthDate;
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
        if (!(obj instanceof User other)) {
            return false;
        }
        return id == other.id
                && Objects.equals(fullName, other.fullName)
                && Objects.equals(email, other.email)
                && Arrays.equals(avatar, other.avatar)
                && Objects.equals(birthDate, other.birthDate);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(id, fullName, email, birthDate);
        result = 31 * result + Arrays.hashCode(avatar);
        return result;
    }

    @Override
    public String toString() {
        int avatarLength = avatar == null ? 0 : avatar.length;
        return "User[id=" + id
                + ", fullName=" + fullName
                + ", email=" + email
                + ", avatarBytes=" + avatarLength
                + ", birthDate=" + birthDate + "]";
    }
}
