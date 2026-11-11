package dev.bartlomiejmilosz.reservations.persistence;

import java.sql.SQLException;
import java.util.Locale;

public final class OracleConstraint {
  public static final int UNIQUE_VIOLATION = 1;
  public static final int PARENT_KEY_NOT_FOUND = 2291;

  private OracleConstraint() {}

  public static boolean matches(Throwable failure, int errorCode, String name) {
    for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
      if (cause instanceof SQLException sql
          && sql.getErrorCode() == errorCode
          && sql.getMessage().toUpperCase(Locale.ROOT).contains("." + name + ")")) {
        return true;
      }
    }
    return false;
  }
}
