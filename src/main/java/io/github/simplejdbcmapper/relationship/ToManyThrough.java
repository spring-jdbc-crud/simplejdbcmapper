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
  private Map<String, String> throughMapArgs1;
  private Map<String, String> throughMapArgs2;

  private String fkPropertyToMainObjId;
  private String fkPropertyToRelatedObjId;
  private String mainObjPropertyToPopulate;

  // flag to support old api.
  private boolean mapConfigured = false;

  private boolean isCompositeKeyMainObj = false;

  private boolean isCompositeKeyRelatedObj = false;

  ToManyThrough(Class<?> mainType, Class<?> relatedType) {
    Assert.notNull(mainType, "mainType must not be null");
    Assert.notNull(relatedType, "relatedType must not be null");
    this.mainType = mainType;
    this.relatedType = relatedType;
  }

  void through(
      Class<?> throughType, String fkPropertyToMainObjId, String fkPropertyToRelatedObjId) {
    Assert.notNull(throughType, "throughType must not be null");
    Assert.notNull(fkPropertyToMainObjId, "fkPropertyToMainObjId must not be null");
    Assert.notNull(fkPropertyToRelatedObjId, "fkPropertyToRelatedObjId must not be null");
    if (mainType == throughType || relatedType == throughType) {
      throw new IllegalArgumentException("throughType cannot be same as mainType or relatedType.");
    }
    this.throughType = throughType;
    this.fkPropertyToMainObjId = fkPropertyToMainObjId;
    this.fkPropertyToRelatedObjId = fkPropertyToRelatedObjId;
  }

  void through(
      Class<?> throughType,
      Map<String, String> mainObjIdToThroughObjFk,
      Map<String, String> relatedObjIdToThroughObjFk) {
    Assert.notNull(throughType, "throughType must not be null");
    Assert.notNull(mainObjIdToThroughObjFk, "mainObjIdToThroughObjFk must not be null");
    Assert.notNull(relatedObjIdToThroughObjFk, "relatedObjIdToThroughObjFk must not be null");
    if (mainType == throughType || relatedType == throughType) {
      throw new IllegalArgumentException("throughType cannot be same as mainType or relatedType.");
    }
    this.throughType = throughType;
    this.throughMapArgs1 = mainObjIdToThroughObjFk;
    this.throughMapArgs2 = relatedObjIdToThroughObjFk;
    mapConfigured = true;

    isCompositeKeyMainObj = mainObjIdToThroughObjFk.size() > 1;

    isCompositeKeyRelatedObj = relatedObjIdToThroughObjFk.size() > 1;
  }

  void populate(String mainObjPropertyToPopulate) {
    Assert.notNull(mainObjPropertyToPopulate, "mainObjPropertyToPopulate must not be null");
    this.mainObjPropertyToPopulate = mainObjPropertyToPopulate;
  }

  <T, U> void process(
      List<T> mainObjList,
      List<U> relatedObjList,
      List<?> throughList,
      String mainObjIdProperty,
      String relatedObjIdProperty) {
    if (CollectionUtils.isEmpty(mainObjList) || CollectionUtils.isEmpty(relatedObjList)) {
      return;
    }
    Map<String, String> mainObjIdToThroughObjFk;
    Map<String, String> relatedObjIdToThroughObjFk;

    if (mapConfigured) {
      mainObjIdToThroughObjFk = throughMapArgs1;
      relatedObjIdToThroughObjFk = throughMapArgs2;
    } else {
      mainObjIdToThroughObjFk = Map.of(mainObjIdProperty, fkPropertyToMainObjId);
      relatedObjIdToThroughObjFk = Map.of(relatedObjIdProperty, fkPropertyToRelatedObjId);
    }

    validateThrough(mainObjIdToThroughObjFk, relatedObjIdToThroughObjFk);
    Method mainObjPropertyToPopulateWriteMethod =
        RelationshipUtils.getWriteMethod(mainType, mainObjPropertyToPopulate);

    ThroughJoiner throughJoiner =
        new ThroughJoiner(
            throughList, mainObjIdToThroughObjFk, relatedObjIdToThroughObjFk, throughType);
    try {
      Map<Object, U> idToRelatedObjMap =
          getIdToRelatedObjMap(relatedObjList, relatedObjIdToThroughObjFk);
      for (T mainObj : mainObjList) {
        processMainObj(
            mainObj,
            idToRelatedObjMap,
            throughJoiner,
            mainObjIdToThroughObjFk,
            mainObjPropertyToPopulateWriteMethod);
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private void validateThrough(
      Map<String, String> mainObjIdToThroughObjFk, Map<String, String> relatedObjIdToThroughObjFk) {
    for (Map.Entry<String, String> entry : mainObjIdToThroughObjFk.entrySet()) {
      Class<?> mainObjPropertyType = RelationshipUtils.getPropertyType(mainType, entry.getKey());
      Class<?> throughObjPropertyType =
          RelationshipUtils.getPropertyType(throughType, entry.getValue());
      if (mainObjPropertyType != throughObjPropertyType) {
        throw new IllegalArgumentException(
            "Conflicting property types. Property type of %s.%s and %s.%s are not the same."
                .formatted(
                    mainType.getSimpleName(),
                    entry.getKey(),
                    throughType.getSimpleName(),
                    entry.getValue()));
      }
    }

    for (Map.Entry<String, String> entry : relatedObjIdToThroughObjFk.entrySet()) {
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
      Map<String, String> mainObjIdToThroughFk,
      Method mainObjPropertyToPopulateWriteMethod)
      throws IllegalAccessException, InvocationTargetException {

    if (mainObj != null) {
      Object mainIdVal = null;
      if (isCompositeKeyMainObj) {
        List values = new ArrayList();
        for (Map.Entry<String, String> entry : mainObjIdToThroughFk.entrySet()) {
          Method m = RelationshipUtils.getReadMethod(mainType, entry.getKey());
          values.add(m.invoke(mainObj));
        }
        if (!values.isEmpty() && !values.contains(null)) {
          mainIdVal = values;
        }
      } else {
        Map.Entry<String, String> firstEntry = mainObjIdToThroughFk.entrySet().iterator().next();
        Method m = RelationshipUtils.getReadMethod(mainType, firstEntry.getKey());
        Object idVal = m.invoke(mainObj);
        if (idVal != null) {
          mainIdVal = idVal;
        }
      }
      List relatedObjIdListFromJoiner = throughJoiner.getRelatedObjIds(mainIdVal);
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

  @SuppressWarnings({"rawtypes", "unchecked"})
  private <U> Map<Object, U> getIdToRelatedObjMap(
      List<U> relatedObjList, Map<String, String> relatedObjIdToThroughObjFk)
      throws IllegalAccessException, InvocationTargetException {
    // relatedObjId - relatedObj
    Map<Object, U> idToRelatedObjMap = new HashMap<>();
    for (U relatedObj : relatedObjList) {
      if (relatedObj != null) {
        Object relatedIdVal = null;
        if (isCompositeKeyRelatedObj) {
          List values = new ArrayList();
          for (Map.Entry<String, String> entry : relatedObjIdToThroughObjFk.entrySet()) {
            Method m = RelationshipUtils.getReadMethod(relatedType, entry.getKey());
            values.add(m.invoke(relatedObj));
          }
          if (!values.isEmpty() && !values.contains(null)) {
            relatedIdVal = values;
          }
        } else {
          Map.Entry<String, String> firstEntry =
              relatedObjIdToThroughObjFk.entrySet().iterator().next();
          Method m = RelationshipUtils.getReadMethod(relatedType, firstEntry.getKey());
          Object idVal = m.invoke(relatedObj);
          if (idVal != null) {
            relatedIdVal = idVal;
          }
        }
        if (relatedIdVal != null) {
          idToRelatedObjMap.put(relatedIdVal, relatedObj);
        }
      }
    }
    return idToRelatedObjMap;
  }

  private static class ThroughJoiner {
    // key: mainObjId value
    // value: list of relatedObjId values
    @SuppressWarnings("rawtypes")
    private Map<Object, List> mainObjIdToManyRelatedObjId = new HashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    public ThroughJoiner(
        List<?> throughList,
        Map<String, String> mainObjIdToThroughFk,
        Map<String, String> relatedObjIdToThroughFk,
        Class<?> throughType) {
      if (CollectionUtils.isEmpty(throughList)) {
        return;
      }
      try {
        for (Object throughObj : throughList) {
          if (throughObj != null) {
            Object mainIdValue =
                getMainObjIdValueFromThrough(throughType, throughObj, mainObjIdToThroughFk);

            Object relatedIdValue =
                getRelatedObjIdValueFromThrough(throughType, throughObj, relatedObjIdToThroughFk);

            if (mainIdValue != null && relatedIdValue != null) {
              List list = mainObjIdToManyRelatedObjId.get(mainIdValue);
              if (list == null) {
                list = new ArrayList();
                list.add(relatedIdValue);
                mainObjIdToManyRelatedObjId.put(mainIdValue, list);
              } else {
                // add to list
                list.add(relatedIdValue);
              }
            }
          }
        }
      } catch (Exception e) {
        throw new MapperException(e.getMessage(), e);
      }
    }

    @SuppressWarnings("rawtypes")
    List getRelatedObjIds(Object mainObjId) {
      return mainObjIdToManyRelatedObjId.get(mainObjId);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Object getMainObjIdValueFromThrough(
        Class<?> throughType, Object throughObj, Map<String, String> mainObjIdToThroughFk)
        throws IllegalAccessException, InvocationTargetException {

      boolean isCompositeKey = mainObjIdToThroughFk.size() > 1;
      Object idVal = null;
      if (isCompositeKey) {
        List compositeIdVal = new ArrayList();
        for (Map.Entry<String, String> entry : mainObjIdToThroughFk.entrySet()) {
          Method m = RelationshipUtils.getReadMethod(throughType, entry.getValue());
          compositeIdVal.add(m.invoke(throughObj));
        }
        idVal = compositeIdVal.contains(null) ? null : compositeIdVal;
      } else {
        Map.Entry<String, String> firstEntry = mainObjIdToThroughFk.entrySet().iterator().next();
        Method m = RelationshipUtils.getReadMethod(throughType, firstEntry.getValue());
        idVal = m.invoke(throughObj);
      }

      return idVal;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Object getRelatedObjIdValueFromThrough(
        Class<?> throughType, Object throughObj, Map<String, String> relatedObjIdToThroughFk)
        throws IllegalAccessException, InvocationTargetException {

      boolean isCompositeKey = relatedObjIdToThroughFk.size() > 1;
      Object idVal = null;
      if (isCompositeKey) {
        List compositeIdVal = new ArrayList();
        for (Map.Entry<String, String> entry : relatedObjIdToThroughFk.entrySet()) {
          Method m = RelationshipUtils.getReadMethod(throughType, entry.getValue());
          compositeIdVal.add(m.invoke(throughObj));
        }
        idVal = compositeIdVal.contains(null) ? null : compositeIdVal;
      } else {
        Map.Entry<String, String> firstEntry = relatedObjIdToThroughFk.entrySet().iterator().next();
        Method m = RelationshipUtils.getReadMethod(throughType, firstEntry.getValue());
        idVal = m.invoke(throughObj);
      }
      return idVal;
    }
  }
}
