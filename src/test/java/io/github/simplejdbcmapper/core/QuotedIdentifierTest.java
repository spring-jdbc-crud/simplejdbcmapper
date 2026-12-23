package io.github.simplejdbcmapper.core;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class QuotedIdentifierTest {
  @Value("${spring.profiles.active}")
  private String profile;

  @Autowired private SimpleJdbcMapper sjm;

  // TABLE catalog schema table

  // COLUMN default quoted uppercase

  // INSERT default quoted uppercase

}
