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
 * This handles the toManyThrough relationship.
 *
 * @author Antony Joseph
 */
class ToManyThrough {
  private final Class<?> mainType;
  private final Class<?> relatedType;
  private Class<?> throughType;
  private Map<String, String> mainObjIdToForeignKey;
  private Map<String, String> relatedObjIdToForeignKey;
  private String mainObjPropertyToPopulate;

  ToManyThrough(Class<?> mainType, Class<?> relatedType) {
    Assert.notNull(mainType, "mainType must not be null");
    Assert.notNull(relatedType, "relatedType must not be null");
    this.mainType = mainType;
    this.relatedType = relatedType;
  }

  void through(
      Class<?> throughType,
      Map<String, String> mainObjIdToForeignKey,
      Map<String, String> relatedObjIdToForeignKey) {
    Assert.notNull(throughType, "throughType must not be null");
    Assert.notNull(mainObjIdToForeignKey, "mainObjIdToForeignKey must not be null");
    Assert.notNull(relatedObjIdToForeignKey, "relatedObjIdToForeignKey must not be null");
    if (mainType == throughType || relatedType == throughType) {
      throw new IllegalArgumentException("throughType cannot be same as mainType or relatedType.");
    }
    this.throughType = throughType;
    this.mainObjIdToForeignKey = mainObjIdToForeignKey;
    this.relatedObjIdToForeignKey = relatedObjIdToForeignKey;
  }

  void populate(String mainObjPropertyToPopulate) {
    Assert.notNull(mainObjPropertyToPopulate, "mainObjPropertyToPopulate must not be null");
    this.mainObjPropertyToPopulate = mainObjPropertyToPopulate;
  }

  <T, U> void process(List<T> mainObjList, List<U> relatedObjList, List<?> throughList) {
    if (CollectionUtils.isEmpty(mainObjList) || CollectionUtils.isEmpty(relatedObjList)) {
      return;
    }
    validateThrough();
    Method mainObjPropertyToPopulateWriteMethod =
        RelationshipUtils.getWriteMethod(mainType, mainObjPropertyToPopulate);
    ThroughJoiner throughJoiner =
        new ThroughJoiner(
            throughList, mainObjIdToForeignKey, relatedObjIdToForeignKey, throughType);
    try {
      Map<Object, U> idToRelatedObjMap = getIdToRelatedObjMap(relatedObjList);
      for (T mainObj : mainObjList) {
        processMainObj(
            mainObj,
            idToRelatedObjMap,
            throughJoiner,
            mainObjIdToForeignKey,
            mainObjPropertyToPopulateWriteMethod);
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private void validateThrough() {
    for (Map.Entry<String, String> entry : mainObjIdToForeignKey.entrySet()) {
      Class<?> mainObjPropertyType = RelationshipUtils.getPropertyType(mainType, entry.getKey());
      Class<?> mainObjToFkPropertyType =
          RelationshipUtils.getPropertyType(throughType, entry.getValue());
      if (mainObjPropertyType != mainObjToFkPropertyType) {
        throw new IllegalArgumentException(
            "Conflicting property types. Property type of %s.%s and %s.%s are not the same."
                .formatted(
                    mainType.getSimpleName(),
                    entry.getKey(),
                    throughType.getSimpleName(),
                    entry.getValue()));
      }
    }

    for (Map.Entry<String, String> entry : relatedObjIdToForeignKey.entrySet()) {
      Class<?> relatedObjPropertyType = RelationshipUtils.getPropertyType(mainType, entry.getKey());
      Class<?> relatedObjToFkPropertyType =
          RelationshipUtils.getPropertyType(throughType, entry.getValue());
      if (relatedObjPropertyType != relatedObjToFkPropertyType) {
        throw new IllegalArgumentException(
            "Conflicting property types. Property type of %s.%s and %s.%s are not the same."
                .formatted(
                    relatedType.getSimpleName(),
                    entry.getKey(),
                    throughType.getSimpleName(),
                    entry.getValue()));
      }
    }
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private <U, T> void processMainObj(
      T mainObj,
      Map<Object, U> idToRelatedObjMap,
      ThroughJoiner throughJoiner,
      Map<String, String> mainObjIdToForeignKey,
      Method mainObjPropertyToPopulateWriteMethod)
      throws IllegalAccessException, InvocationTargetException {

    if (mainObj != null) {
      List mainIdValue = new ArrayList();
      for (Map.Entry<String, String> entry : mainObjIdToForeignKey.entrySet()) {
        Method m = RelationshipUtils.getReadMethod(mainType, entry.getKey());
        mainIdValue.add(m.invoke(mainObj));
      }
      List relatedObjIdListFromJoiner = throughJoiner.getRelatedObjIds(mainIdValue);
      List<U> populaterList = new ArrayList<>();
      if (!CollectionUtils.isEmpty(relatedObjIdListFromJoiner)) {
        for (Object relatedObjId : relatedObjIdListFromJoiner) {
          U relatedObj = idToRelatedObjMap.get(relatedObjId);
          if (relatedObj != null) {
            populaterList.add(relatedObj);
          }
        }
      }
      setMainObjValue(mainObj, populaterList, mainObjPropertyToPopulateWriteMethod);
    }
  }

  private <T, U> void setMainObjValue(
      T mainObj, List<U> populaterList, Method mainObjPropertyToPopulateWriteMethod) {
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

  private <U> Map<Object, U> getIdToRelatedObjMap(List<U> relatedObjList)
      throws IllegalAccessException, InvocationTargetException {
    // relatedObjId - relatedObj
    Map<Object, U> idToRelatedObjMap = new HashMap<>();
    for (U relatedObj : relatedObjList) {
      if (relatedObj != null) {

        List relatedIdValue = new ArrayList();

        for (Map.Entry<String, String> entry : relatedObjIdToForeignKey.entrySet()) {
          Method m = RelationshipUtils.getReadMethod(throughType, entry.getKey());
          relatedIdValue.add(m.invoke(relatedObj));
        }
        if (relatedIdValue != null) {
          idToRelatedObjMap.put(relatedIdValue, relatedObj);
        }
      }
    }
    return idToRelatedObjMap;
  }

  private static class ThroughJoiner {
    // key: mainObjId value
    // value: list of relatedObjId values
    @SuppressWarnings("rawtypes")
    private Map<Object, List> mainObjIdMap = new HashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    public ThroughJoiner(
        List<?> throughList,
        Map<String, String> mainObjIdToForeignKey,
        Map<String, String> relatedObjIdToForeignKey,
        Class<?> throughType) {
      if (CollectionUtils.isEmpty(throughList)) {
        return;
      }
      try {

        for (Object throughObj : throughList) {

          if (throughObj != null) {
            List mainIdValue = new ArrayList();
            List relatedIdValue = new ArrayList();

            for (Map.Entry<String, String> entry : mainObjIdToForeignKey.entrySet()) {
              Method m = RelationshipUtils.getReadMethod(throughType, entry.getKey());
              mainIdValue.add(m.invoke(throughObj));
            }

            for (Map.Entry<String, String> entry : relatedObjIdToForeignKey.entrySet()) {
              Method m = RelationshipUtils.getReadMethod(throughType, entry.getKey());
              relatedIdValue.add(m.invoke(throughObj));
            }

            List list = mainObjIdMap.get(mainIdValue);
            if (list == null) {
              list = new ArrayList();
              list.add(relatedIdValue);
              mainObjIdMap.put(mainIdValue, list);
            } else {
              // add to list
              list.add(relatedIdValue);
            }
          }
        }
      } catch (Exception e) {
        throw new MapperException(e.getMessage(), e);
      }
    }

    @SuppressWarnings("rawtypes")
    List getRelatedObjIds(Object mainObjId) {
      return mainObjIdMap.get(mainObjId);
    }
  }
}
