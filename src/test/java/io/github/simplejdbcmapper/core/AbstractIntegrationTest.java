package io.github.simplejdbcmapper.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.mssqlserver.MSSQLServerContainer;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.oracle.OracleContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Sets up the database containers for postgres, mysql, oracle, sqlserver
 *
 * <pre>
 * 1. To run from command line:
 * mvn test -Dspring.profiles.active=postgres
 * mvn test -Dspring.profiles.active=mysql
 * mvn test -Dspring.profiles.active=oracle
 * mvn test -Dspring.profiles.active=sqlserver
 * </pre>
 *
 * 2. To run in the IDE you will have to set the environment variable appropriately
 */
@SuppressWarnings("resource")
public abstract class AbstractIntegrationTest {
  private static final Logger logger = LoggerFactory.getLogger(AbstractIntegrationTest.class);

  @ServiceConnection static final Object DATABASE_CONTAINER;

  static {
    String profile = System.getProperty("spring.profiles.active");

    if ("postgres".equals(profile)) {
      DATABASE_CONTAINER =
          new PostgreSQLContainer("postgres:18-alpine")
              .withDatabaseName("schema1")
              .withInitScripts("postgres_ddl.sql", "postgres_data.sql");
    } else if ("mysql".equals(profile)) {
      DATABASE_CONTAINER =
          new MySQLContainer("mysql:8.4")
              .withDatabaseName("schema1")
              .withInitScripts("mysql_ddl.sql", "mysql_data.sql");
    } else if ("oracle".equals(profile)) {
      DATABASE_CONTAINER =
          new OracleContainer("gvenzl/oracle-free:23-slim-faststart")
              .withUsername("SCHEMA1")
              .withPassword("schema1_password")
              .withInitScripts("oracle_ddl.sql", "oracle_data.sql");
    } else if ("sqlserver".equals(profile)) {
      DATABASE_CONTAINER =
          new MSSQLServerContainer("mcr.microsoft.com/mssql/server:2022-CU20-ubuntu-22.04")
              .acceptLicense()
              .withInitScripts("sqlserver_ddl.sql", "sqlserver_data.sql");
    } else {
      DATABASE_CONTAINER = new Object();
      logger.error(
          "Environment variable spring.profiles.active should be set to one of the following: postgres, mysql, oracle, sqlserver");
      System.exit(1);
    }
  }
}
