package io.github.simplejdbcmapper.config;

import io.github.simplejdbcmapper.core.SimpleJdbcMapper;
import java.time.LocalDateTime;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SimpleJdbcMapperConfig {

  @Bean
  public SimpleJdbcMapper simpleJdbcMapper(DataSource dataSource) {
    String profile = System.getProperty("spring.profiles.active");

    SimpleJdbcMapper sjm;
    if ("sqlserver".equals(profile)) {
      sjm = new SimpleJdbcMapper(dataSource);
    } else {
      sjm = new SimpleJdbcMapper(dataSource, "schema1");
    }

    sjm.setRecordAuditedBySupplier(() -> "tester");
    sjm.setRecordAuditedOnSupplier(() -> LocalDateTime.now());
    return sjm;
  }
}
