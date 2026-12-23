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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;

/**
 * This handles the toMany relationship.
 *
 * @author Antony Joseph
 */
class ToMany extends AbstractRelationship {
  private final Class<?> mainType;
  private final Class<?> relatedType;
  private Method mainObjPropertyToPopulateWriteMethod;
  private JoinProperties joinProperties;

  ToMany(Class<?> mainType, Class<?> relatedType) {
    Assert.notNull(mainType, "mainType must not be null");
    Assert.notNull(relatedType, "relatedType must not be null");
    this.mainType = mainType;
    this.relatedType = relatedType;
  }

  void joinOn(String mainObjIdProperty, String relatedObjFkProperty) {
    Assert.notNull(mainObjIdProperty, "mainObjIdProperty must not be null");
    Assert.notNull(relatedObjFkProperty, "relatedObjFkProperty must not be null");
    joinOn(new JoinProperties(mainObjIdProperty, relatedObjFkProperty));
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
      Map<Object, List<U>> relatedObjsToFk = mapRelatedObjsToFk(relatedObjList);
      JoinKey mainIdJoinKey = getJoinKey(this.mainType, this.joinProperties.getValues().keySet());
      for (T mainObj : mainObjList) {
        if (mainObj != null) {
          Object mainIdVal = getJoinKeyValue(mainObj, mainIdJoinKey);
          List<U> populaterList = relatedObjsToFk.get(mainIdVal);
          if (populaterList == null) {
            populaterList = new ArrayList<>();
          }
          populateProperty(mainObj, populaterList);
        }
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private <T, U> void populateProperty(T mainObj, List<U> populaterList) {
    try {
      this.mainObjPropertyToPopulateWriteMethod.invoke(mainObj, populaterList);
    } catch (Exception e) {
      throw new MapperException(
          e.getMessage()
              + ". Invoking "
              + this.mainObjPropertyToPopulateWriteMethod
              + " with value "
              + populaterList,
          e);
    }
  }

  private <U> Map<Object, List<U>> mapRelatedObjsToFk(List<U> relatedObjList)
      throws IllegalAccessException, InvocationTargetException {
    // using right properties of JoinProperties
    JoinKey relatedFkJoinKey =
        getJoinKey(this.relatedType, this.joinProperties.getValues().values());
    // relatedObjFk - List of relatedObj
    Map<Object, List<U>> relatedObjsByFk = new HashMap<>();
    for (U relatedObj : relatedObjList) {
      if (relatedObj != null) {
        Object relatedFkVal = getJoinKeyValue(relatedObj, relatedFkJoinKey);
        if (relatedFkVal != null) {
          List<U> list = relatedObjsByFk.get(relatedFkVal);
          if (list == null) {
            list = new ArrayList<>();
            list.add(relatedObj);
            relatedObjsByFk.put(relatedFkVal, list);
          } else {
            list.add(relatedObj);
          }
        }
      }
    }
    return relatedObjsByFk;
  }
}
