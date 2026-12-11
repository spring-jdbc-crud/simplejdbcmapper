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
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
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

    // TODO make sure map values are unique

    this.throughType = throughType;
    this.throughMapArgs1 = mainObjIdToThroughObjFk;
    this.throughMapArgs2 = relatedObjIdToThroughObjFk;
    mapConfigured = true;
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
      mainObjIdToThroughObjFk = new TreeMap<>(throughMapArgs1);
      relatedObjIdToThroughObjFk = new TreeMap<>(throughMapArgs2);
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

  @SuppressWarnings({"rawtypes"})
  private <U, T> void processMainObj(
      T mainObj,
      Map<Object, U> idToRelatedObjMap,
      ThroughJoiner throughJoiner,
      Map<String, String> mainObjIdToThroughFk,
      Method mainObjPropertyToPopulateWriteMethod)
      throws IllegalAccessException, InvocationTargetException {

    List<IdPropertyDetail> mainObjIdPropertyDetails =
        getIdPropertyDetails(mainType, mainObjIdToThroughFk.keySet());

    if (mainObj != null) {
      Object mainIdVal = getObjIdValue(mainObj, mainObjIdPropertyDetails);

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

  private <U> Map<Object, U> getIdToRelatedObjMap(
      List<U> relatedObjList, Map<String, String> relatedObjIdToThroughObjFk)
      throws IllegalAccessException, InvocationTargetException {
    // relatedObjId - relatedObj
    Map<Object, U> idToRelatedObjMap = new HashMap<>();

    List<IdPropertyDetail> relatedObjIdPropertyDetails =
        getIdPropertyDetails(relatedType, relatedObjIdToThroughObjFk.keySet());

    for (U relatedObj : relatedObjList) {
      if (relatedObj != null) {
        Object relatedIdVal = getObjIdValue(relatedObj, relatedObjIdPropertyDetails);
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
      List<IdPropertyDetail> mainObjIdPropertyDetails =
          getIdPropertyDetails(throughType, mainObjIdToThroughFk.values());

      List<IdPropertyDetail> relatedObjIdPropertyDetails =
          getIdPropertyDetails(throughType, relatedObjIdToThroughFk.values());

      try {
        for (Object throughObj : throughList) {
          if (throughObj != null) {
            Object mainIdValue = getObjIdValue(throughObj, mainObjIdPropertyDetails);
            Object relatedIdValue = getObjIdValue(throughObj, relatedObjIdPropertyDetails);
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
  }

  private static List<IdPropertyDetail> getIdPropertyDetails(
      Class<?> clazz, Collection<String> throughFkPropertyNames) {
    List<IdPropertyDetail> idPropertDetails = new ArrayList<>();
    for (String propertyName : throughFkPropertyNames.stream().sorted().toList()) {
      Method m = RelationshipUtils.getReadMethod(clazz, propertyName);
      idPropertDetails.add(new IdPropertyDetail(propertyName, m));
    }
    return idPropertDetails;
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private static Object getObjIdValue(Object throughObj, List<IdPropertyDetail> idPropertyDetails)
      throws IllegalAccessException, InvocationTargetException {
    boolean isCompositeKey = idPropertyDetails.size() > 1;
    Object idVal = null;
    if (isCompositeKey) {
      List compositeIdVal = new ArrayList();
      for (IdPropertyDetail idPropertyDetail : idPropertyDetails.stream().sorted().toList()) {
        compositeIdVal.add(idPropertyDetail.propertyReadMethod.invoke(throughObj));
      }
      idVal = compositeIdVal.contains(null) ? null : compositeIdVal;
    } else {
      IdPropertyDetail idPropertyDetail = idPropertyDetails.get(0);
      idVal = idPropertyDetail.propertyReadMethod.invoke(throughObj);
    }

    return idVal;
  }

  record IdPropertyDetail(String propertyName, Method propertyReadMethod) {}
}
