package iwish.server.features.video.data;

import iwish.server.features.video.domain.VideoRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class JdbcVideoRepository implements VideoRepository {
    private static final String EXISTS_BY_ITEM =
            "SELECT 1 FROM GIFT_VIDEOS v "
            + "JOIN GIFT_COMPLETIONS gc ON gc.COMPLETION_ID = v.COMPLETION_ID "
            + "WHERE gc.WISH_ITEM_ID = ? FETCH FIRST 1 ROWS ONLY";

    private static final String FIND_COMPLETION_ID =
            "SELECT COMPLETION_ID FROM GIFT_COMPLETIONS WHERE WISH_ITEM_ID = ?";

    private static final String INSERT_COMPLETION =
            "INSERT INTO GIFT_COMPLETIONS (WISH_ITEM_ID) VALUES (?)";

    private static final String INSERT_VIDEO =
            "INSERT INTO GIFT_VIDEOS (COMPLETION_ID, UPLOADED_BY, FILE_PATH, SIZE_BYTES) "
            + "VALUES (?, ?, ?, ?)";

    private static final String FIND_WISH_ITEM_BY_COMPLETION =
            "SELECT WISH_ITEM_ID FROM GIFT_COMPLETIONS WHERE COMPLETION_ID = ?";

    private static final String FIND_BY_ITEM =
            "SELECT v.VIDEO_ID, v.COMPLETION_ID, gc.WISH_ITEM_ID, v.UPLOADED_BY, v.FILE_PATH, v.SIZE_BYTES "
            + "FROM GIFT_VIDEOS v "
            + "JOIN GIFT_COMPLETIONS gc ON gc.COMPLETION_ID = v.COMPLETION_ID "
            + "WHERE gc.WISH_ITEM_ID = ?";

    private final Supplier<Connection> connections;

    public JdbcVideoRepository(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public boolean existsByWishItemId(int wishItemId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(EXISTS_BY_ITEM)) {
            preparedStatement.setInt(1, wishItemId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new VideoDataException("Could not check video existence for wish item " + wishItemId, e);
        }
    }

    @Override
    public int insert(int wishItemId, int uploadedBy, String filePath, int sizeBytes) {
        try {
            int completionId = findOrCreateCompletionId(wishItemId);
            try (PreparedStatement preparedStatement = connections.get()
                    .prepareStatement(INSERT_VIDEO, Statement.RETURN_GENERATED_KEYS)) {
                preparedStatement.setInt(1, completionId);
                preparedStatement.setInt(2, uploadedBy);
                preparedStatement.setString(3, filePath);
                preparedStatement.setInt(4, sizeBytes);
                preparedStatement.executeUpdate();
                try (ResultSet generatedKeys = preparedStatement.getGeneratedKeys()) {
                    if (!generatedKeys.next()) {
                        throw new VideoDataException("No VIDEO_ID returned", null);
                    }
                    return generatedKeys.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new VideoDataException("Could not save gift video for wish item " + wishItemId, e);
        }
    }

    @Override
    public Optional<Integer> findWishItemIdByCompletionId(int completionId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(FIND_WISH_ITEM_BY_COMPLETION)) {
            preparedStatement.setInt(1, completionId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(resultSet.getInt(1));
            }
        } catch (SQLException e) {
            throw new VideoDataException("Could not resolve wish item for completion " + completionId, e);
        }
    }

    @Override
    public Optional<VideoRecord> findByWishItemId(int wishItemId) {
        try (PreparedStatement preparedStatement = connections.get().prepareStatement(FIND_BY_ITEM)) {
            preparedStatement.setInt(1, wishItemId);
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(new VideoRecord(
                        resultSet.getInt("VIDEO_ID"),
                        resultSet.getInt("COMPLETION_ID"),
                        resultSet.getInt("WISH_ITEM_ID"),
                        resultSet.getInt("UPLOADED_BY"),
                        resultSet.getString("FILE_PATH"),
                        resultSet.getInt("SIZE_BYTES")));
            }
        } catch (SQLException e) {
            throw new VideoDataException("Could not load gift video for wish item " + wishItemId, e);
        }
    }

    private int findOrCreateCompletionId(int wishItemId) throws SQLException {
        try (PreparedStatement findStatement = connections.get().prepareStatement(FIND_COMPLETION_ID)) {
            findStatement.setInt(1, wishItemId);
            try (ResultSet resultSet = findStatement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt("COMPLETION_ID");
                }
            }
        }
        try (PreparedStatement insertStatement = connections.get()
                .prepareStatement(INSERT_COMPLETION, Statement.RETURN_GENERATED_KEYS)) {
            insertStatement.setInt(1, wishItemId);
            insertStatement.executeUpdate();
            try (ResultSet generatedKeys = insertStatement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new VideoDataException("No COMPLETION_ID returned", null);
                }
                return generatedKeys.getInt(1);
            }
        }
    }
}
