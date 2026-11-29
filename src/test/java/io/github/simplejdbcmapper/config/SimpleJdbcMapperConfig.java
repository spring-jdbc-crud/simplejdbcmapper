package io.github.simplejdbcmapper.config;

import io.github.simplejdbcmapper.core.SimpleJdbcMapper;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SimpleJdbcMapperConfig {

  @Bean
  public SimpleJdbcMapper simpleJdbcMapper(DataSource dataSource) {
    String profile = System.getProperty("spring.profiles.active");
    if ("sqlserver".equals(profile)) {
      return new SimpleJdbcMapper(dataSource);
    }
    return new SimpleJdbcMapper(dataSource, "schema1");
  }
}
