package dev.bartlomiejmilosz.reservations.persistence;

import jakarta.persistence.EntityManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.hibernate.Session;

public final class GeneratedIdInsert {
  private GeneratedIdInsert() {}

  @FunctionalInterface
  public interface Parameters {
    void bind(PreparedStatement statement) throws SQLException;
  }

  public static long execute(EntityManager entityManager, String sql, Parameters parameters) {
    return entityManager
        .unwrap(Session.class)
        .doReturningWork(connection -> {
          // Oracle needs the column name to return the numeric identity key.
          try (var statement = connection.prepareStatement(sql, new String[] {"ID"})) {
            parameters.bind(statement);
            statement.executeUpdate();
            try (var keys = statement.getGeneratedKeys()) {
              if (!keys.next()) {
                throw new SQLException("Oracle did not return the generated ID.");
              }
              return keys.getLong(1);
            }
          }
        });
  }
}
