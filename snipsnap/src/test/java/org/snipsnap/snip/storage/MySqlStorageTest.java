package org.snipsnap.snip.storage;

import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import javax.sql.DataSource;

/**
 * The same with a MySQL server, only if MYSQL_URL tells where it is. See docs/development.adoc.
 */
@EnabledIfEnvironmentVariable(named = "MYSQL_URL", matches = ".+")
public class MySqlStorageTest extends JDBCStorageTest {
  private static HikariDataSource shared;

  protected DataSource createDataSource() {
    if (null == shared) {
      // names the driver like the application does, otherwise the one of Mckoi is asked first
      shared = new HikariDataSource();
      shared.setDriverClassName("com.mysql.cj.jdbc.Driver");
      shared.setJdbcUrl(System.getenv("MYSQL_URL"));
      shared.setUsername("snipsnap");
      shared.setPassword("smoketest");
      shared.setMaximumPoolSize(2);
    }
    return shared;
  }
}
