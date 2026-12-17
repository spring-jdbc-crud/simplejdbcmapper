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
class ToManyThrough extends AbstractRelationship {
  private final Class<?> mainType;
  private final Class<?> relatedType;
  private Class<?> throughType;
  private JoinCondition jcMainIdToThroughFk;
  private JoinCondition jcRelatedIdToThroughFk;
  private String fkPropertyToMainObjId;
  private String fkPropertyToRelatedObjId;
  private String mainObjPropertyToPopulate;

  private boolean joinConditionConfigured = false;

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
    if (this.mainType == throughType || this.relatedType == throughType) {
      throw new IllegalArgumentException("throughType cannot be same as mainType or relatedType.");
    }
    this.throughType = throughType;
    // don't have enough information to create the joinCondition yet. The mainType id and
    // relatedType id that are needed to create the joinCondition is available only when method
    // process() is invoked. See process()
    this.fkPropertyToMainObjId = fkPropertyToMainObjId;
    this.fkPropertyToRelatedObjId = fkPropertyToRelatedObjId;
  }

  void through(
      Class<?> throughType, JoinCondition mainIdToThroughFk, JoinCondition relatedIdToThroughFk) {
    Assert.notNull(throughType, "throughType must not be null");
    Assert.notNull(mainIdToThroughFk, "mainIdToThroughFk must not be null");
    Assert.notNull(relatedIdToThroughFk, "relatedIdToThroughFk must not be null");

    if (!mainIdToThroughFk.hasValues()) {
      throw new IllegalArgumentException("mainIdToThroughFk must not be empty");
    }
    if (!relatedIdToThroughFk.hasValues()) {
      throw new IllegalArgumentException("relatedIdToThroughFk must not be empty");
    }
    if (this.mainType == throughType || this.relatedType == throughType) {
      throw new IllegalArgumentException("throughType cannot be same as mainType or relatedType.");
    }
    this.throughType = throughType;
    this.jcMainIdToThroughFk = mainIdToThroughFk;
    this.jcRelatedIdToThroughFk = relatedIdToThroughFk;
    this.joinConditionConfigured = true;
  }

  void populate(String mainObjPropertyToPopulate) {
    Assert.notNull(mainObjPropertyToPopulate, "mainObjPropertyToPopulate must not be null");
    this.mainObjPropertyToPopulate = mainObjPropertyToPopulate;
  }

  <T, U> void process(
      List<T> mainList,
      List<U> relatedList,
      List<?> throughList,
      List<String> mainIdPropertyNames,
      List<String> relatedIdPropertyNames) {
    if (!this.joinConditionConfigured
        && (CollectionUtils.isEmpty(mainIdPropertyNames)
            || CollectionUtils.isEmpty(relatedIdPropertyNames))) {
      throw new IllegalStateException(
          "Could not find Main/Related object id property names. "
              + "Try using method through(Class, joinCondition, joinCondition) when building the relationship.");
    }
    if (CollectionUtils.isEmpty(mainList)
        || CollectionUtils.isEmpty(relatedList)
        || CollectionUtils.isEmpty(throughList)) {
      return;
    }
    JoinCondition mainIdToThroughFkJc = null;
    JoinCondition relatedIdToThroughFkJc = null;
    if (this.joinConditionConfigured) {
      mainIdToThroughFkJc = this.jcMainIdToThroughFk;
      relatedIdToThroughFkJc = this.jcRelatedIdToThroughFk;
    } else {
      mainIdToThroughFkJc =
          new JoinCondition(mainIdPropertyNames.get(0), this.fkPropertyToMainObjId);
      relatedIdToThroughFkJc =
          new JoinCondition(relatedIdPropertyNames.get(0), this.fkPropertyToRelatedObjId);
    }
    validateThrough(mainIdToThroughFkJc, relatedIdToThroughFkJc);
    Method mainObjPropertyToPopulateWriteMethod =
        getWriteMethod(this.mainType, this.mainObjPropertyToPopulate);

    @SuppressWarnings("rawtypes")
    Map<Object, List> mainIdToManyRelatedId =
        mapMainIdToManyRelatedIdFromThroughList(
            this.throughType, throughList, mainIdToThroughFkJc, relatedIdToThroughFkJc);
    Map<Object, U> relatedObjById = mapRelatedObjById(relatedList, relatedIdToThroughFkJc);
    JoinKey mainIdJoinKey = getJoinKey(this.mainType, mainIdToThroughFkJc.getValues().keySet());
    try {
      for (T mainObj : mainList) {
        processMainObj(
            mainObj,
            relatedObjById,
            mainIdToManyRelatedId,
            mainIdJoinKey,
            mainObjPropertyToPopulateWriteMethod);
      }
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }

  private void validateThrough(
      JoinCondition mainIdToThroughFkJc, JoinCondition relatedIdToThroughFkJc) {
    validateJoinCondition(this.mainType, this.throughType, mainIdToThroughFkJc);
    validateJoinCondition(this.relatedType, this.throughType, relatedIdToThroughFkJc);
  }

  @SuppressWarnings({"rawtypes"})
  private <U, T> void processMainObj(
      T mainObj,
      Map<Object, U> relatedObjById,
      Map<Object, List> mainIdToManyRelatedId,
      JoinKey mainIdJoinKey,
      Method mainObjPropertyToPopulateWriteMethod)
      throws IllegalAccessException, InvocationTargetException {

    if (mainObj != null) {
      Object mainIdVal = getJoinKeyValue(mainObj, mainIdJoinKey);
      List relatedIdList = mainIdToManyRelatedId.get(mainIdVal);
      List<U> populaterList = new ArrayList<>();
      if (!CollectionUtils.isEmpty(relatedIdList)) {
        for (Object relatedObjId : relatedIdList) {
          U relatedObj = relatedObjById.get(relatedObjId);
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

  private <U> Map<Object, U> mapRelatedObjById(
      List<U> relatedList, JoinCondition relatedIdToThroughFkJc) {
    Map<Object, U> relatedObjById = new HashMap<>();
    JoinKey relatedObjIdJoinKey =
        getJoinKey(this.relatedType, relatedIdToThroughFkJc.getValues().keySet());
    try {
      for (U relatedObj : relatedList) {
        if (relatedObj != null) {
          Object relatedIdVal = getJoinKeyValue(relatedObj, relatedObjIdJoinKey);
          if (relatedIdVal != null) {
            relatedObjById.put(relatedIdVal, relatedObj);
          }
        }
      }
    } catch (Exception e) {
      throw new MapperException(e);
    }
    return relatedObjById;
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private Map<Object, List> mapMainIdToManyRelatedIdFromThroughList(
      Class<?> throughType,
      List<?> throughList,
      JoinCondition mainIdToThroughFkJc,
      JoinCondition relatedIdToThroughFkJc) {
    if (CollectionUtils.isEmpty(throughList)) {
      return new HashMap<>();
    }
    // using rightOperand of joinCondition
    JoinKey mainIdJoinKey = getJoinKey(throughType, mainIdToThroughFkJc.getValues().values());
    // using rightOperand of joinCondition
    JoinKey relatedIdJoinKey = getJoinKey(throughType, relatedIdToThroughFkJc.getValues().values());
    Map<Object, List> mainIdToManyRelatedId = new HashMap<>();
    try {
      for (Object throughObj : throughList) {
        if (throughObj != null) {
          Object mainIdVal = getJoinKeyValue(throughObj, mainIdJoinKey);
          Object relatedIdVal = getJoinKeyValue(throughObj, relatedIdJoinKey);
          if (mainIdVal != null && relatedIdVal != null) {
            List list = mainIdToManyRelatedId.get(mainIdVal);
            if (list == null) {
              list = new ArrayList();
              list.add(relatedIdVal);
              mainIdToManyRelatedId.put(mainIdVal, list);
            } else {
              list.add(relatedIdVal);
            }
          }
        }
      }
      return mainIdToManyRelatedId;
    } catch (Exception e) {
      throw new MapperException(e.getMessage(), e);
    }
  }
}
