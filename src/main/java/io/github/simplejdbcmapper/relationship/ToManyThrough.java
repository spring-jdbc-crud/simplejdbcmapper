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
      Map<String, String> mainIdToThroughFk,
      Map<String, String> relatedIdToThroughFk) {
    Assert.notNull(throughType, "throughType must not be null");
    Assert.notNull(mainIdToThroughFk, "mainIdToThroughFk must not be null");
    Assert.notNull(relatedIdToThroughFk, "relatedIdToThroughFk must not be null");
    if (mainType == throughType || relatedType == throughType) {
      throw new IllegalArgumentException("throughType cannot be same as mainType or relatedType.");
    }

    // TODO make sure map values are unique

    this.throughType = throughType;
    this.throughMapArgs1 = mainIdToThroughFk;
    this.throughMapArgs2 = relatedIdToThroughFk;
    mapConfigured = true;
  }

  void populate(String mainObjPropertyToPopulate) {
    Assert.notNull(mainObjPropertyToPopulate, "mainObjPropertyToPopulate must not be null");
    this.mainObjPropertyToPopulate = mainObjPropertyToPopulate;
  }

  <T, U> void process(
      List<T> mainList,
      List<U> relatedList,
      List<?> throughList,
      String mainIdProperty,
      String relatedIdProperty) {
    if (CollectionUtils.isEmpty(mainList)
        || CollectionUtils.isEmpty(relatedList)
        || CollectionUtils.isEmpty(throughList)) {
      return;
    }
    Map<String, String> mainIdToThroughFk;
    Map<String, String> relatedIdToThroughFk;
    if (mapConfigured) {
      mainIdToThroughFk = throughMapArgs1;
      relatedIdToThroughFk = throughMapArgs2;
    } else {
      // single column id
      mainIdToThroughFk = Map.of(mainIdProperty, fkPropertyToMainObjId);
      relatedIdToThroughFk = Map.of(relatedIdProperty, fkPropertyToRelatedObjId);
    }
    validateThrough(mainIdToThroughFk, relatedIdToThroughFk);
    Method mainObjPropertyToPopulateWriteMethod =
        RelationshipUtils.getWriteMethod(mainType, mainObjPropertyToPopulate);
    // main object id - list of related object ids
    @SuppressWarnings("rawtypes")
    Map<Object, List> mainIdToManyRelatedId =
        buildMainIdToManyRelatedIdFromThroughList(
            throughList, mainIdToThroughFk, relatedIdToThroughFk, throughType);
    // related object id - related object
    Map<Object, U> idToRelatedObjMap =
        buildIdToRelatedObjMapFromRelatedList(relatedList, relatedIdToThroughFk);
    try {
      for (T mainObj : mainList) {
        processMainObj(
            mainObj,
            idToRelatedObjMap,
            mainIdToManyRelatedId,
            mainIdToThroughFk,
            mainObjPropertyToPopulateWriteMethod);
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private void validateThrough(
      Map<String, String> mainIdToThroughFk, Map<String, String> relatedIdToThroughFk) {
    for (Map.Entry<String, String> entry : mainIdToThroughFk.entrySet()) {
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

    for (Map.Entry<String, String> entry : relatedIdToThroughFk.entrySet()) {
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
      Map<Object, List> mainIdToManyRelatedId,
      Map<String, String> mainIdToThroughFk,
      Method mainObjPropertyToPopulateWriteMethod)
      throws IllegalAccessException, InvocationTargetException {
    List<IdPropertyDetail> mainIdPropertyDetails =
        getIdPropertyDetails(mainType, mainIdToThroughFk.keySet());
    if (mainObj != null) {
      Object mainIdVal = getObjIdValue(mainObj, mainIdPropertyDetails);
      List relatedIdList = mainIdToManyRelatedId.get(mainIdVal);
      List<U> populaterList = new ArrayList<>();
      if (!CollectionUtils.isEmpty(relatedIdList)) {
        for (Object relatedObjId : relatedIdList) {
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

  private <U> Map<Object, U> buildIdToRelatedObjMapFromRelatedList(
      List<U> relatedList, Map<String, String> relatedIdToThroughFk) {
    // related object id - related object
    Map<Object, U> idToRelatedObjMap = new HashMap<>();
    List<IdPropertyDetail> relatedObjIdPropertyDetails =
        getIdPropertyDetails(relatedType, relatedIdToThroughFk.keySet());
    try {
      for (U relatedObj : relatedList) {
        if (relatedObj != null) {
          Object relatedIdVal = getObjIdValue(relatedObj, relatedObjIdPropertyDetails);
          if (relatedIdVal != null) {
            idToRelatedObjMap.put(relatedIdVal, relatedObj);
          }
        }
      }
    } catch (Exception e) {
      throw new MapperException(e);
    }
    return idToRelatedObjMap;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  public Map<Object, List> buildMainIdToManyRelatedIdFromThroughList(
      List<?> throughList,
      Map<String, String> mainIdToThroughFk,
      Map<String, String> relatedIdToThroughFk,
      Class<?> throughType) {
    if (CollectionUtils.isEmpty(throughList)) {
      return new HashMap<>();
    }

    Map<Object, List> mainIdToManyRelatedId = new HashMap<>();

    List<IdPropertyDetail> mainIdPropertyDetails =
        getIdPropertyDetails(throughType, mainIdToThroughFk.values());

    List<IdPropertyDetail> relatedIdPropertyDetails =
        getIdPropertyDetails(throughType, relatedIdToThroughFk.values());

    try {
      for (Object throughObj : throughList) {
        if (throughObj != null) {
          Object mainIdValue = getObjIdValue(throughObj, mainIdPropertyDetails);
          Object relatedIdValue = getObjIdValue(throughObj, relatedIdPropertyDetails);
          if (mainIdValue != null && relatedIdValue != null) {
            List list = mainIdToManyRelatedId.get(mainIdValue);
            if (list == null) {
              list = new ArrayList();
              list.add(relatedIdValue);
              mainIdToManyRelatedId.put(mainIdValue, list);
            } else {
              // add to list
              list.add(relatedIdValue);
            }
          }
        }
      }
      return mainIdToManyRelatedId;
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private List<IdPropertyDetail> getIdPropertyDetails(
      Class<?> clazz, Collection<String> propertyNames) {
    List<IdPropertyDetail> idPropertDetails = new ArrayList<>(propertyNames.size());
    for (String propertyName : propertyNames.stream().sorted().toList()) {
      Method m = RelationshipUtils.getReadMethod(clazz, propertyName);
      idPropertDetails.add(new IdPropertyDetail(propertyName, m));
    }
    return idPropertDetails;
  }

  private Object getObjIdValue(Object obj, List<IdPropertyDetail> idPropertyDetails)
      throws IllegalAccessException, InvocationTargetException {
    boolean isCompositeKey = idPropertyDetails.size() > 1;
    Object idVal = null;
    if (isCompositeKey) {
      List<Object> compositeIdVal = new ArrayList<>(idPropertyDetails.size());
      for (IdPropertyDetail idPropertyDetail : idPropertyDetails) {
        compositeIdVal.add(idPropertyDetail.propertyReadMethod.invoke(obj));
      }
      idVal = compositeIdVal.contains(null) ? null : compositeIdVal;
    } else {
      IdPropertyDetail idPropertyDetail = idPropertyDetails.get(0);
      idVal = idPropertyDetail.propertyReadMethod.invoke(obj);
    }
    return idVal;
  }

  record IdPropertyDetail(String propertyName, Method propertyReadMethod) {}
}
