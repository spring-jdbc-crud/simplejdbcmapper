package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.OrderLine;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.relationship.RelationshipMapper;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class RelationshipMapperExtractorTest extends AbstractIntegrationTest {
  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void
      givenMultiEntity_whenUsingResultSetExtractor_thenExtractionUsingEntityRowMapperAndItsOffsetIsAccurate() {

    MultiEntity multiEntity =
        new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol").add(Product.class, "p");

    String sql =
        """
        SELECT %s
        FROM orders o
        LEFT JOIN order_line ol ON  o.id = ol.order_id
        LEFT JOIN product p ON ol.product_id = p.id
        WHERE o.id <= 4
        """
            .formatted(sjm.getSqlColumns(multiEntity));

    RelationshipMapper relationshipMapper =
        sjm.getJdbcTemplate().query(sql, sjm.resultSetExtractor(multiEntity));

    List<Order> orders = relationshipMapper.getList(Order.class);
    List<OrderLine> orderLines = relationshipMapper.getList(OrderLine.class);
    List<Product> products = relationshipMapper.getList(Product.class);

    // test the last columns to make sure EntityRowMapper offsets work.
    assertEquals("order last col", orders.get(0).getLastMappedCol());
    assertEquals("orderline last col", orderLines.get(0).getLastMappedCol());
    assertEquals("product last col", products.get(0).getLastMappedCol());
  }

  @Test
  void givenMultiEntity_whenUsingResultSetExtractor_thenEachEntityListIsUniqueById() {

    MultiEntity multiEntity =
        new MultiEntity().add(Order.class, "o").add(OrderLine.class, "ol").add(Product.class, "p");

    String sql =
        """
        SELECT %s
        FROM orders o
        LEFT JOIN order_line ol ON  o.id = ol.order_id
        LEFT JOIN product p ON ol.product_id = p.id
        WHERE o.id <= 4
        """
            .formatted(sjm.getSqlColumns(multiEntity));

    RelationshipMapper relationshipMapper =
        sjm.getJdbcTemplate().query(sql, sjm.resultSetExtractor(multiEntity));

    List<Order> orders = relationshipMapper.getList(Order.class);
    List<OrderLine> orderLines = relationshipMapper.getList(OrderLine.class);
    List<Product> products = relationshipMapper.getList(Product.class);

    // check extractor only returns unique ids.
    Set<Long> seen = new HashSet<>();
    Set<Long> duplicates =
        orders.stream().map(Order::getId).filter(id -> !seen.add(id)).collect(Collectors.toSet());
    assertEquals(0, duplicates.size());

    Set<Integer> seen2 = new HashSet<>();
    Set<Integer> duplicates2 =
        orderLines.stream()
            .map(OrderLine::getOrderLineId)
            .filter(id -> !seen2.add(id))
            .collect(Collectors.toSet());
    assertEquals(0, duplicates2.size());

    Set<Integer> seen3 = new HashSet<>();
    Set<Integer> duplicates3 =
        products.stream()
            .map(Product::getId)
            .filter(id -> !seen3.add(id))
            .collect(Collectors.toSet());
    assertEquals(0, duplicates3.size());
  }
}
