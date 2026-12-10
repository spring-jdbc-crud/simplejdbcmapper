package io.github.simplejdbcmapper.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.simplejdbcmapper.model.Customer;
import io.github.simplejdbcmapper.model.Employee;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.Person;
import io.github.simplejdbcmapper.model.Product;
import io.github.simplejdbcmapper.model.ProductWithNoAuditAnnotationFields;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;

@SpringBootTest
class CachingTest extends AbstractIntegrationTest {

  @Value("${spring.profiles.active}")
  private String profile;

  @Autowired private SimpleJdbcMapper sjm;

  @Test
  void givenFindByIdCache_whenFindByIdWithSameAndDifferentClasses_thenCacheCountIsAccurate() {
    FindOperation fo = TestUtils.getFindOperation(sjm);
    SimpleCache<Class<?>, String> cache = TestUtils.getFindByIdSqlCache(fo);
    cache.clear();

    sjm.findById(Order.class, 1l);
    assertEquals(1, cache.size());

    sjm.findById(Order.class, 2l);
    assertEquals(1, cache.size());

    sjm.findById(Customer.class, 1);
    assertEquals(2, cache.size());
  }

  @Test
  void givenInsertCache_whenInsertWithSameAndDifferentClasses_thenCacheCountIsAccurate() {
    InsertOperation io = TestUtils.getInsertOperation(sjm);
    SimpleCache<Class<?>, SimpleJdbcInsert> cache = TestUtils.getInsertSqlCache(io);
    cache.clear();

    Order order = new Order();
    order.setOrderDate(LocalDateTime.now());
    order.setCustomerId(2);

    sjm.insert(order);
    assertEquals(1, cache.size());

    sjm.delete(order);

    order = new Order();
    order.setOrderDate(LocalDateTime.now());
    order.setCustomerId(2);
    sjm.insert(order);
    assertEquals(1, cache.size());

    sjm.delete(order);

    Customer customer = new Customer();
    customer.setLastName("xyz");
    customer.setFirstName("abc");
    sjm.insert(customer);
    assertEquals(2, cache.size());
    sjm.delete(customer);
  }

  @Test
  void givenUpdateCache_whenUpdateWithSameAndDifferentClasses_thenCacheCountIsAccurate() {
    UpdateOperation uo = TestUtils.getUpdateOperation(sjm);
    SimpleCache<Class<?>, SqlAndParams> cache = TestUtils.getUpdateSqlCache(uo);
    cache.clear();

    Customer customer = new Customer();
    customer.setLastName("xyz");
    customer.setFirstName("abc");
    sjm.insert(customer);

    customer.setLastName("a");
    sjm.update(customer);
    assertEquals(1, cache.size());

    customer.setLastName("b");
    sjm.update(customer);
    assertEquals(1, cache.size());

    Product product = new Product();
    product.setId(10022);
    product.setName("xyz");
    sjm.insert(product);

    product.setName("abc");
    sjm.update(product);
    assertEquals(2, cache.size());

    product.setName("aaa");
    sjm.update(product);
    assertEquals(2, cache.size());

    sjm.delete(customer);

    sjm.delete(product);
  }

  @Test
  void
      givenUpdateSpecificPropertiesCache_whenUpdateWithSameAndDifferentProperties_TheCacheCountIsAccurate() {
    UpdateOperation uo = TestUtils.getUpdateOperation(sjm);
    SimpleCache<String, SqlAndParams> cache = TestUtils.getUpdateSpecificPropertiesSqlCache(uo);
    cache.clear();

    ProductWithNoAuditAnnotationFields product = new ProductWithNoAuditAnnotationFields();
    product.setId(811);
    product.setName("p-811");
    product.setCost(4.75);
    sjm.insert(product);

    sjm.updateSpecificProperties(product, "cost");
    assertEquals(1, cache.size());

    sjm.updateSpecificProperties(product, "cost");
    assertEquals(1, cache.size());

    sjm.updateSpecificProperties(product, "name");
    assertEquals(2, cache.size());

    sjm.updateSpecificProperties(product, "cost", "name");
    assertEquals(3, cache.size());

    sjm.updateSpecificProperties(product, "cost", "name");
    assertEquals(3, cache.size());

    // same properties but order is reversed should still successful from cache
    sjm.updateSpecificProperties(product, "name", "cost");
    assertEquals(3, cache.size());

    product.setVersion(1);
    sjm.updateSpecificProperties(product, "cost", "name", "version");
    assertEquals(4, cache.size());

    sjm.updateSpecificProperties(
        product, "cost", "name", "version", "createdOn", "createdBy", "updatedOn");
    assertEquals(5, cache.size());

    sjm.delete(product);
  }

  @Test
  void
      givenColumnsCache_whenGettingSqlColumnsWithSameAndDifferentClasses_thenCacheCountIsAccurate() {
    SimpleJdbcMapperSupport sjms = TestUtils.getSimpleJdbcMapperSupport(sjm);
    SqlColumnsProvider scp = TestUtils.getSqlColumnsProvider(sjms);

    SimpleCache<Class<?>, String> cache = TestUtils.getSqlColumnsCache(scp);
    cache.clear();

    sjms.getSqlColumns(Customer.class);
    assertEquals(1, cache.size());

    sjms.getSqlColumns(Customer.class);
    assertEquals(1, cache.size());

    sjms.getSqlColumns(Product.class);
    assertEquals(2, cache.size());

    sjms.getSqlColumns(Product.class);
    assertEquals(2, cache.size());
  }

  @Test
  void
      givenSqlColumnsAliasCache_whenGettingSqlColumnsWithSameAndDiffentClassesWithSameAndDifferentAliases_thenCacheCountIsAccurate() {
    SimpleJdbcMapperSupport sjms = TestUtils.getSimpleJdbcMapperSupport(sjm);
    SqlColumnsProvider scp = TestUtils.getSqlColumnsProvider(sjms);
    SimpleCache<String, String> cache = TestUtils.getSqlColumnsAliasCache(scp);
    cache.clear();

    sjms.getSqlColumns(Customer.class, "t1");
    assertEquals(1, cache.size());

    sjms.getSqlColumns(Customer.class, "t1");
    assertEquals(1, cache.size());

    sjms.getSqlColumns(Product.class, "p1");
    assertEquals(2, cache.size());

    sjms.getSqlColumns(Product.class, "p1");
    assertEquals(2, cache.size());

    sjms.getSqlColumns(Product.class, "p2");
    assertEquals(3, cache.size());
  }

  @Test
  void
      givenDeleteCache_whenDeletingWithClassOrIdWithSameAndDifferentClasses_thenCacheCountIsAccurate() {
    DeleteOperation dop = TestUtils.getDeleteOperation(sjm);
    SimpleCache<Class<?>, String> cache = TestUtils.getDeleteSqlCache(dop);
    cache.clear();

    Order ord = new Order();
    ord.setId(801l);
    sjm.delete(ord);
    assertEquals(1, cache.size());

    sjm.deleteById(Order.class, 802l);
    assertEquals(1, cache.size());

    Product prod = new Product();
    prod.setId(901);
    sjm.delete(prod);
    assertEquals(2, cache.size());

    sjm.deleteById(Product.class, 902);
    assertEquals(2, cache.size());
  }

  @Test
  void
      givenTableMappingCache_whenCrudOperationsWithSameAndDifferentClasses_thenCacheCountIsAccurate() {
    SimpleJdbcMapperSupport sjms = TestUtils.getSimpleJdbcMapperSupport(sjm);
    TableMappingProvider tmpr = TestUtils.getTableMappingProvider(sjms);
    SimpleCache<Class<?>, TableMapping> cache = TestUtils.getTableMappingCache(tmpr);
    cache.clear();

    sjm.findById(Customer.class, 1);
    assertEquals(1, cache.size());

    Product prod = new Product();
    prod.setId(3121);
    prod.setName("xyz");
    sjm.insert(prod);
    assertEquals(2, cache.size());

    prod.setCost(10.25);
    sjm.update(prod);
    assertEquals(2, cache.size());

    prod.setCost(20.22);
    sjm.updateSpecificProperties(prod, "cost");
    assertEquals(2, cache.size());

    sjm.delete(prod);
    assertEquals(2, cache.size());

    Employee emp = new Employee();
    emp.setId(Integer.valueOf(1));
    emp.setFirstName("abc");
    emp.setLastName("xyz");
    sjm.update(emp);
    assertEquals(3, cache.size());

    Person person = new Person();
    person.setPersonId("person101");
    person.setFirstName("mike");
    sjm.updateSpecificProperties(person, "firstName");
    assertEquals(4, cache.size());
  }

  @Test
  void givenSimpleCache_whenPutAndRemove_thenCacheCountIsAccurate() {
    // cache capacity 2
    SimpleCache<String, String> cache = new SimpleCache<>(2);
    cache.put("key1", "value1");
    assertEquals(1, cache.size());

    cache.put("key2", "value2");
    assertEquals(2, cache.size());

    cache.put("key3", "value3");
    assertEquals(2, cache.size());

    cache.remove("key1");
    assertEquals(1, cache.size());
  }
}
