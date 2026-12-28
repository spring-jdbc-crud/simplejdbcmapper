/*
 * Copyright 2025-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package io.github.simplejdbcmapper.relationship;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.util.Assert;
import org.springframework.util.ReflectionUtils;
import org.springframework.util.StringUtils;

/**
 * Some common methods for Relationships
 *
 * @author Antony Joseph
 */
abstract class AbstractRelationship {
  private static final String IS_PREFIX = "is";
  private static final String GET_PREFIX = "get";
  private static final String SET_PREFIX = "set";

  MethodHandle getReadMethodHandle(Class<?> clazz, String propertyName) {
    Class<?> propertyType = getPropertyType(clazz, propertyName);
    String getter = GET_PREFIX + StringUtils.capitalize(propertyName);
    MethodType methodType = MethodType.methodType(propertyType);
    try {
      return MethodHandleUtils.getMethodHandle(new MethodHandleKey(clazz, getter, methodType));
    } catch (Exception e) {
      // try with 'is' getter
      String isGetter = IS_PREFIX + StringUtils.capitalize(propertyName);
      return MethodHandleUtils.getMethodHandle(new MethodHandleKey(clazz, isGetter, methodType));
    }
  }

  MethodHandle getWriteMethodHandle(Class<?> clazz, String propertyName) {
    Class<?> propertyType = getPropertyType(clazz, propertyName);
    String setter = SET_PREFIX + StringUtils.capitalize(propertyName);
    MethodType methodType = MethodType.methodType(void.class, propertyType);
    return MethodHandleUtils.getMethodHandle(new MethodHandleKey(clazz, setter, methodType));
  }

  Class<?> getPropertyType(Class<?> clazz, String propertyName) {
    Field field = ReflectionUtils.findField(clazz, propertyName);
    if (field != null) {
      return field.getType();
    } else {
      throw new IllegalArgumentException(
          "Invalid argument. Property name %s does not exist for %s"
              .formatted(propertyName, clazz.getName()));
    }
  }

  void validateJoinProperties(
      Class<?> leftOperandType, Class<?> rightOperandType, JoinProperties joinProperties) {
    Assert.notNull(joinProperties, "joinProperties must not be null");
    if (!joinProperties.hasValues()) {
      throw new IllegalArgumentException("joinProperties must not be empty");
    }
    for (Map.Entry<String, String> entry : joinProperties.getValues().entrySet()) {
      Class<?> leftOperandPropertyType = getPropertyType(leftOperandType, entry.getKey());
      Class<?> rightOperandPropertyType = getPropertyType(rightOperandType, entry.getValue());
      if (leftOperandPropertyType != rightOperandPropertyType) {
        throw new IllegalArgumentException(
            "Conflicting property types. Property type of %s.%s and %s.%s are not the same."
                .formatted(
                    leftOperandType.getSimpleName(),
                    entry.getKey(),
                    rightOperandType.getSimpleName(),
                    entry.getValue()));
      }
    }
  }

  JoinKey getJoinKey(Class<?> clazz, Collection<String> propertyNames) {
    List<JoinPropertyGetter> joinPropertyGetters = new ArrayList<>(propertyNames.size());
    for (String propertyName : propertyNames) {
      MethodHandle mh = getReadMethodHandle(clazz, propertyName);
      joinPropertyGetters.add(new JoinPropertyGetter(propertyName, mh));
    }
    return new JoinKey(joinPropertyGetters);
  }

  Object getJoinKeyValue(Object obj, JoinKey joinKey) throws Throwable {
    List<JoinPropertyGetter> joinPropertyGetters = joinKey.joinPropertyGetters();
    boolean isCompositeKey = joinPropertyGetters.size() > 1;
    Object val = null;
    if (isCompositeKey) {
      List<Object> compositeVal = new ArrayList<>(joinPropertyGetters.size());
      for (JoinPropertyGetter propertyGetter : joinPropertyGetters) {
        compositeVal.add(propertyGetter.readMethodHandle().invoke(obj));
      }
      val = compositeVal.contains(null) ? null : compositeVal;
    } else {
      val = joinPropertyGetters.get(0).readMethodHandle().invoke(obj);
    }
    return val;
  }

  // This is the key whose value is matched between entities.
  // This will handle single/composite keys
  record JoinKey(List<JoinPropertyGetter> joinPropertyGetters) {}

  record JoinPropertyGetter(String propertyName, MethodHandle readMethodHandle) {}
}
