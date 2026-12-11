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
import java.util.TreeMap;
import org.springframework.util.Assert;
import org.springframework.util.CollectionUtils;

/**
 * This handles the toOne relationship.
 *
 * @author Antony Joseph
 */
class ToOne {
  private final Class<?> mainType;
  private final Class<?> relatedType;
  private Method mainObjPropertyToPopulateWriteMethod;
  private Join[] joinPropertyArray;
  private boolean isCompositeKey;

  ToOne(Class<?> mainType, Class<?> relatedType) {
    Assert.notNull(mainType, "mainType must not be null");
    Assert.notNull(relatedType, "relatedType must not be null");
    this.mainType = mainType;
    this.relatedType = relatedType;
  }

  void joinOn(String mainObjJoinProperty, String relatedObjJoinProperty) {
    Assert.notNull(mainObjJoinProperty, "mainObjJoinProperty must not be null");
    Assert.notNull(relatedObjJoinProperty, "relatedObjJoinProperty must not be null");
    joinOn(Map.of(mainObjJoinProperty, relatedObjJoinProperty));
  }

  void joinOn(Map<String, String> joinProperties) {
    validateJoinOnMap(joinProperties);
    joinPropertyArray = getJoinPropertyArray(joinProperties);
    isCompositeKey = joinPropertyArray.length > 1;
  }

  void populate(String mainObjPropertyToPopulate) {
    Assert.notNull(mainObjPropertyToPopulate, "mainObjPropertyToPopulate must not be null");
    this.mainObjPropertyToPopulateWriteMethod =
        RelationshipUtils.getWriteMethod(mainType, mainObjPropertyToPopulate);
  }

  <T, U> void process(List<T> mainObjList, List<U> relatedObjList) {
    if (CollectionUtils.isEmpty(mainObjList) || CollectionUtils.isEmpty(relatedObjList)) {
      return;
    }
    try {
      Map<Object, U> joinPropToRelatedObjMap = getJoinPropToRelatedObjMap(relatedObjList);
      for (T mainObj : mainObjList) {
        if (mainObj != null) {
          Object val = null;
          if (isCompositeKey) {
            val = getMainObjCompositeKeyValue(mainObj);
          } else {
            val = joinPropertyArray[0].mainObjPropertyReadMethod.invoke(mainObj);
          }
          U relatedObj = joinPropToRelatedObjMap.get(val);
          populateProperty(mainObj, relatedObj);
        }
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private void validateJoinOnMap(Map<String, String> joinProperties) {
    Assert.notNull(joinProperties, "joinProperties must not be null");
    if (joinProperties.size() == 0) {
      throw new IllegalArgumentException("map for joinProperties cannot be empty");
    }
    for (Map.Entry<String, String> entry : joinProperties.entrySet()) {
      if (entry.getKey() == null || entry.getValue() == null) {
        throw new IllegalArgumentException(
            "map key/value entries for joinProperties cannot be null");
      }
      Class<?> mainObjJoinPropertyType =
          RelationshipUtils.getPropertyType(mainType, entry.getKey());
      Class<?> relatedObjJoinPropertyType =
          RelationshipUtils.getPropertyType(relatedType, entry.getValue());
      if (mainObjJoinPropertyType != relatedObjJoinPropertyType) {
        throw new IllegalArgumentException(
            "Conflicting property types. Property type of %s.%s and %s.%s are not the same."
                .formatted(
                    mainType.getSimpleName(),
                    entry.getKey(),
                    relatedType.getSimpleName(),
                    entry.getValue()));
      }
    }
  }

  private Join[] getJoinPropertyArray(Map<String, String> joinProperties) {
    List<Join> joinPropertyList = new ArrayList<>(joinProperties.size());
    for (Map.Entry<String, String> entry : new TreeMap<>(joinProperties).entrySet()) {
      Method mainObjPropertyReadMethod = RelationshipUtils.getReadMethod(mainType, entry.getKey());
      Method relatedObjPropertyReadMethod =
          RelationshipUtils.getReadMethod(relatedType, entry.getValue());
      joinPropertyList.add(
          new Join(
              entry.getKey(),
              entry.getValue(),
              mainObjPropertyReadMethod,
              relatedObjPropertyReadMethod));
    }
    return joinPropertyList.toArray(Join[]::new);
  }

  private <U, T> void populateProperty(T mainObj, U relatedObj) {
    try {
      mainObjPropertyToPopulateWriteMethod.invoke(mainObj, relatedObj);
    } catch (Exception e) {
      throw new MapperException(
          e.getMessage()
              + ". Invoking "
              + mainObjPropertyToPopulateWriteMethod
              + " with value "
              + relatedObj,
          e);
    }
  }

  private <U> Map<Object, U> getJoinPropToRelatedObjMap(List<U> relatedObjList)
      throws IllegalAccessException, InvocationTargetException {
    Map<Object, U> joinPropToRelatedObjMap = new HashMap<>();
    for (U relatedObj : relatedObjList) {
      if (relatedObj != null) {
        Object val = null;
        if (isCompositeKey) {
          val = getRelatedObjCompositeKeyValue(relatedObj);
        } else {
          val = joinPropertyArray[0].relatedObjPropertyReadMethod.invoke(relatedObj);
        }
        if (val != null) {
          joinPropToRelatedObjMap.put(val, relatedObj);
        }
      }
    }
    return joinPropToRelatedObjMap;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private List getMainObjCompositeKeyValue(Object mainObj)
      throws IllegalAccessException, InvocationTargetException {
    List compositeKey = new ArrayList(joinPropertyArray.length);
    for (int i = 0; i < joinPropertyArray.length; i++) {
      Object val = joinPropertyArray[i].mainObjPropertyReadMethod.invoke(mainObj);
      compositeKey.add(val);
    }
    return compositeKey.contains(null) ? null : compositeKey;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private List getRelatedObjCompositeKeyValue(Object relatedObj)
      throws IllegalAccessException, InvocationTargetException {
    List compositeKey = new ArrayList(joinPropertyArray.length);
    for (int i = 0; i < joinPropertyArray.length; i++) {
      Object val = joinPropertyArray[i].relatedObjPropertyReadMethod.invoke(relatedObj);
      compositeKey.add(val);
    }
    return compositeKey.contains(null) ? null : compositeKey;
  }

  record Join(
      String mainObjProperty,
      String relatedObjProperty,
      Method mainObjPropertyReadMethod,
      Method relatedObjPropertyReadMethod) {}
}
