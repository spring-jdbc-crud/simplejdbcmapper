package io.github.simplejdbcmapper.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.simplejdbcmapper.core.AbstractIntegrationTest;
import io.github.simplejdbcmapper.model.Employee;
import io.github.simplejdbcmapper.model.Order;
import io.github.simplejdbcmapper.model.Product;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class MethodHandleUtilsTest extends AbstractIntegrationTest {

  @Test
  void givenKey_whenGetMethodHandle_thenGetsMethodHandle() {
    MethodHandle mh =
        MethodHandleUtils.getMethodHandle(
            new MethodHandleKey(Order.class, "getId", MethodType.methodType(Long.class)));
    assertNotNull(mh);
  }

  @Test
  void givenInvalidMethodName_whenGetMethodHandle_thenException() {
    Assertions.assertThrows(
        Exception.class,
        () -> {
          MethodHandleUtils.getMethodHandle(
              new MethodHandleKey(
                  Order.class, "setOrderLine", MethodType.methodType(void.class, List.class)));
        });
  }

  @Test
  void givenKeys_whenGetMethodHandle_thenCacheCountIsAccurate() {
    MethodHandleUtils.clearCache();

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(Order.class, "getId", MethodType.methodType(Long.class)));
    assertEquals(1, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(
            Order.class, "setOrderLines", MethodType.methodType(void.class, List.class)));
    assertEquals(2, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(Order.class, "getId", MethodType.methodType(Long.class)));
    assertEquals(2, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(
            Order.class, "setOrderLines", MethodType.methodType(void.class, List.class)));
    assertEquals(2, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(Product.class, "getId", MethodType.methodType(Integer.class)));
    assertEquals(3, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(Product.class, "getDescription", MethodType.methodType(String.class)));
    assertEquals(4, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(
            Employee.class, "setSkills", MethodType.methodType(void.class, List.class)));
    assertEquals(5, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(Product.class, "getDescription", MethodType.methodType(String.class)));
    assertEquals(5, MethodHandleUtils.getCacheSize());

    MethodHandleUtils.getMethodHandle(
        new MethodHandleKey(
            Employee.class, "setSkills", MethodType.methodType(void.class, List.class)));
    assertEquals(5, MethodHandleUtils.getCacheSize());
  }
}
