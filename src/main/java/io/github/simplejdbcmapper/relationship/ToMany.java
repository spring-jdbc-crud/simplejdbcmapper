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
 * This handles the toMany relationship.
 *
 * @author Antony Joseph
 */
class ToMany {
  private final Class<?> mainType;
  private final Class<?> relatedType;

  private Method mainObjPropertyToPopulateWriteMethod;

  private Join[] joinPropertyArray;

  private boolean isCompositeKey;

  ToMany(Class<?> mainType, Class<?> relatedType) {
    Assert.notNull(mainType, "mainType must not be null");
    Assert.notNull(relatedType, "relatedType must not be null");
    this.mainType = mainType;
    this.relatedType = relatedType;
  }

  void joinOn(String mainObjIdProperty, String relatedObjFkProperty) {
    Assert.notNull(mainObjIdProperty, "mainObjIdProperty must not be null");
    Assert.notNull(relatedObjFkProperty, "relatedObjFkProperty must not be null");

    joinOn(Map.of(mainObjIdProperty, relatedObjFkProperty));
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
      Map<Object, List<U>> fkToRelatedObjListMap = getFkToRelatedObjListMap(relatedObjList);
      for (T mainObj : mainObjList) {
        if (mainObj != null) {
          Object val = null;
          if (isCompositeKey) {
            val = getMainObjCompositeIdValue(mainObj);
          } else {
            val = joinPropertyArray[0].mainObjIdPropertyReadMethod.invoke(mainObj);
          }
          List<U> populaterList = fkToRelatedObjListMap.get(val);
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
      mainObjPropertyToPopulateWriteMethod.invoke(mainObj, populaterList);
    } catch (Exception e) {
      throw new MapperException(
          e.getMessage()
              + ". Invoking "
              + mainObjPropertyToPopulateWriteMethod
              + " with value "
              + populaterList,
          e);
    }
  }

  private <U> Map<Object, List<U>> getFkToRelatedObjListMap(List<U> relatedObjList)
      throws IllegalAccessException, InvocationTargetException {
    // relatedObjFk - List of relatedObj
    Map<Object, List<U>> foreignKeyToListMap = new HashMap<>();
    for (U relatedObj : relatedObjList) {
      if (relatedObj != null) {
        Object val = null;
        if (isCompositeKey) {
          val = getRelatedObjCompositeFkValue(relatedObj);
        } else {
          val = joinPropertyArray[0].relatedObjFkPropertyReadMethod.invoke(relatedObj);
        }
        if (val != null) {
          List<U> list = foreignKeyToListMap.get(val);
          if (list == null) {
            list = new ArrayList<>();
            list.add(relatedObj);
            foreignKeyToListMap.put(val, list);
          } else {
            list.add(relatedObj);
          }
        }
      }
    }
    return foreignKeyToListMap;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private Object getMainObjCompositeIdValue(Object mainObj)
      throws IllegalAccessException, InvocationTargetException {
    List compositeId = new ArrayList(joinPropertyArray.length);
    for (int i = 0; i < joinPropertyArray.length; i++) {
      Object val = joinPropertyArray[i].mainObjIdPropertyReadMethod.invoke(mainObj);
      compositeId.add(val);
    }
    return compositeId.contains(null) ? null : compositeId;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private Object getRelatedObjCompositeFkValue(Object relatedObj)
      throws IllegalAccessException, InvocationTargetException {
    List compositeFk = new ArrayList(joinPropertyArray.length);
    for (int i = 0; i < joinPropertyArray.length; i++) {
      Object val = joinPropertyArray[i].relatedObjFkPropertyReadMethod.invoke(relatedObj);
      compositeFk.add(val);
    }
    return compositeFk.contains(null) ? null : compositeFk;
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
      Method mainObjIdPropertyReadMethod =
          RelationshipUtils.getReadMethod(mainType, entry.getKey());
      Method relatedObjFkPropertyReadMethod =
          RelationshipUtils.getReadMethod(relatedType, entry.getValue());
      joinPropertyList.add(
          new Join(
              entry.getKey(),
              entry.getValue(),
              mainObjIdPropertyReadMethod,
              relatedObjFkPropertyReadMethod));
    }
    return joinPropertyList.toArray(Join[]::new);
  }

  record Join(
      String mainObjIdProperty,
      String relatedObjFkProperty,
      Method mainObjIdPropertyReadMethod,
      Method relatedObjFkPropertyReadMethod) {}
}
