package org.snipsnap.snip.storage;

import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The same with the bundled database.
 */
public class MckoiStorageTest extends JDBCStorageTest {
  // creating a database takes a while
  private static DataSource shared;

  protected DataSource createDataSource() throws Exception {
    if (null == shared) {
      shared = create();
    }
    return shared;
  }

  private static DataSource create() throws Exception {
    Path directory = Files.createTempDirectory(Path.of("target"), "mckoi");
    Path config = directory.resolve("mckoidb.conf");
    try (InputStream in = MckoiStorageTest.class.getResourceAsStream("/defaults/mckoidb.conf")) {
      Files.copy(in, config);
    }
    // the database stops with its last connection and is slow to start, so keep it open like the application does
    HikariDataSource pool = new HikariDataSource();
    pool.setDriverClassName("com.mckoi.JDBCDriver");
    pool.setJdbcUrl("jdbc:mckoi:local://" + config + "?create_or_boot=true");
    pool.setUsername("snipsnap");
    pool.setPassword("snipsnap");
    pool.setConnectionTestQuery("SELECT 1");
    pool.setMaximumPoolSize(2);
    return pool;
  }
}
