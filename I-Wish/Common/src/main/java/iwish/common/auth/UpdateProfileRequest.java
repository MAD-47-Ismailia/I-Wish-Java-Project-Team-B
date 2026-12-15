package iwish.common.auth;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Objects;

public final class UpdateProfileRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final byte[] avatar;
    private final boolean removeAvatar;
    private final LocalDate birthDate;

    public UpdateProfileRequest(byte[] avatar, boolean removeAvatar, LocalDate birthDate) {
        if (avatar != null && removeAvatar) {
            throw new IllegalArgumentException("Cannot provide avatar bytes and removeAvatar=true at the same time.");
        }
        this.avatar = avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
        this.removeAvatar = removeAvatar;
        this.birthDate = birthDate;
    }

    public byte[] getAvatar() {
        return avatar == null ? null : Arrays.copyOf(avatar, avatar.length);
    }

    public boolean hasAvatar() {
        return avatar != null && avatar.length > 0;
    }

    public boolean isRemoveAvatar() {
        return removeAvatar;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof UpdateProfileRequest other)) {
            return false;
        }
        return removeAvatar == other.removeAvatar
                && Arrays.equals(avatar, other.avatar)
                && Objects.equals(birthDate, other.birthDate);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(removeAvatar, birthDate);
        result = 31 * result + Arrays.hashCode(avatar);
        return result;
    }

    @Override
    public String toString() {
        int avatarLength = avatar == null ? 0 : avatar.length;
        return "UpdateProfileRequest[avatarBytes=" + avatarLength
                + ", removeAvatar=" + removeAvatar
                + ", hasBirthDate=" + (birthDate != null) + "]";
    }
}
