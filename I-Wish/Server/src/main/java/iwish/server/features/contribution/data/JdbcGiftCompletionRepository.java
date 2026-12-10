package iwish.server.features.contribution.data;

import iwish.server.features.contribution.domain.GiftCompletionRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import java.util.function.Supplier;

public final class JdbcGiftCompletionRepository implements GiftCompletionRepository {
    private static final String INSERT = "INSERT INTO GIFT_COMPLETIONS (WISH_ITEM_ID) VALUES (?)";

    private final Supplier<Connection> connections;

    public JdbcGiftCompletionRepository(Supplier<Connection> connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    @Override
    public int insert(int wishItemId) {
        try (PreparedStatement statement =
                     connections.get().prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, wishItemId);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new ContributionDataException("No id returned for gift completion", null);
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new ContributionDataException("Could not complete wish item " + wishItemId, e);
        }
    }
}
