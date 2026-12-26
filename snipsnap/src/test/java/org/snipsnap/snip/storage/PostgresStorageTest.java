package org.snipsnap.snip.storage;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import javax.sql.DataSource;

/**
 * The same with a PostgreSQL server, only if POSTGRES_URL tells where it is. See docs/development.adoc.
 */
@EnabledIfEnvironmentVariable(named = "POSTGRES_URL", matches = ".+")
public class PostgresStorageTest extends JDBCStorageTest {
  private static HikariDataSource shared;

  protected DataSource createDataSource() {
    if (null == shared) {
      // names the driver like the application does, otherwise the one of Mckoi is asked first
      shared = new HikariDataSource();
      shared.setDriverClassName("org.postgresql.Driver");
      shared.setJdbcUrl(System.getenv("POSTGRES_URL"));
      shared.setUsername("snipsnap");
      shared.setPassword("smoketest");
      shared.setMaximumPoolSize(2);
    }
    return shared;
  }
}
