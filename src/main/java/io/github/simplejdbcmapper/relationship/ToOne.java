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

import io.github.simplejdbcmapper.exception.MapperException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;

/**
 * This handles the toOne relationship.
 *
 * @author Antony Joseph
 */
class ToOne extends AbstractRelationship {
  private final Class<?> mainType;
  private final Class<?> relatedType;
  private Method mainObjPropertyToPopulateWriteMethod;
  private JoinProperties joinProperties;

  ToOne(Class<?> mainType, Class<?> relatedType) {
    Assert.notNull(mainType, "mainType must not be null");
    Assert.notNull(relatedType, "relatedType must not be null");
    this.mainType = mainType;
    this.relatedType = relatedType;
  }

  void joinOn(String mainObjProperty, String relatedObjProperty) {
    Assert.notNull(mainObjProperty, "mainObjProperty must not be null");
    Assert.notNull(relatedObjProperty, "relatedObjProperty must not be null");
    joinOn(new JoinProperties(mainObjProperty, relatedObjProperty));
  }

  void joinOn(JoinProperties joinProperties) {
    validateJoinProperties(this.mainType, this.relatedType, joinProperties);
    this.joinProperties = joinProperties;
  }

  void populate(String mainObjPropertyToPopulate) {
    Assert.notNull(mainObjPropertyToPopulate, "mainObjPropertyToPopulate must not be null");
    this.mainObjPropertyToPopulateWriteMethod =
        getWriteMethod(this.mainType, mainObjPropertyToPopulate);
  }

  <T, U> void process(List<T> mainObjList, List<U> relatedObjList) {
    if (CollectionUtils.isEmpty(mainObjList) || CollectionUtils.isEmpty(relatedObjList)) {
      return;
    }
    try {
      Map<Object, U> relatedObjByFk = mapRelatedObjByFk(relatedObjList);
      JoinKey mainObjJoinKey = getJoinKey(this.mainType, this.joinProperties.getValues().keySet());
      for (T mainObj : mainObjList) {
        if (mainObj != null) {
          Object mainObjJoinKeyVal = getJoinKeyValue(mainObj, mainObjJoinKey);
          U relatedObj = relatedObjByFk.get(mainObjJoinKeyVal);
          populateProperty(mainObj, relatedObj);
        }
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private <U, T> void populateProperty(T mainObj, U relatedObj) {
    try {
      this.mainObjPropertyToPopulateWriteMethod.invoke(mainObj, relatedObj);
    } catch (Exception e) {
      throw new MapperException(
          e.getMessage()
              + ". Invoking "
              + this.mainObjPropertyToPopulateWriteMethod
              + " with value "
              + relatedObj,
          e);
    }
  }

  private <U> Map<Object, U> mapRelatedObjByFk(List<U> relatedObjList)
      throws IllegalAccessException, InvocationTargetException {
    // using right properties of JoinProperties
    JoinKey relatedObjJoinKey =
        getJoinKey(this.relatedType, this.joinProperties.getValues().values());
    Map<Object, U> relatedObjByFk = new HashMap<>();
    for (U relatedObj : relatedObjList) {
      if (relatedObj != null) {
        Object relatedFkVal = getJoinKeyValue(relatedObj, relatedObjJoinKey);
        if (relatedFkVal != null) {
          relatedObjByFk.put(relatedFkVal, relatedObj);
        }
      }
    }
    return relatedObjByFk;
  }
}
