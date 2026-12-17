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

import io.github.simplejdbcmapper.relationship.RelationshipFluent.Populate;
import org.springframework.util.Assert;

/**
 * The relationship definition. It is thread safe and can be used with different query results which
 * have the same relationship.
 *
 * <pre>
 * Relationship orderToManyOrderLine =
 *      Relationshp.type(Order.class).toMany(OrderLine.class).match("id", "orderId").populate("orderLines");
 *
 * {@code List<Order>} orders = relationshipMapper.assemble(orderToManyOrderLine).getList(Order.class);
 *
 * </pre>
 *
 * <p>For more details see the <a href=
 * "https://github.com/spring-jdbc-crud/simplejdbcmapper#assembling-relationships-from-sql-queries">documentation</a>
 *
 * @author Antony Joseph
 */
public class Relationship {
  static final String TO_MANY = "toMany";
  static final String TO_ONE = "toOne";
  static final String TO_MANY_THROUGH = "toManyThrough";

  private final Class<?> mainType;
  private final Class<?> relatedType;
  private final Class<?> throughType;
  private final ToOne toOne;
  private final ToMany toMany;
  private final ToManyThrough toManyThrough;
  private final String relationshipType;

  Relationship(RelationshipBuilder builder) {
    this.mainType = builder.mainType;
    this.relatedType = builder.relatedType;
    this.throughType = builder.throughType;
    this.toOne = builder.toOne;
    this.toMany = builder.toMany;
    this.toManyThrough = builder.toManyThrough;
    this.relationshipType = builder.relationshipType;
  }

  /**
   * Starts the relationship fluent flow.
   *
   * @param type the main object type
   * @return RelationshipFluent.RelationshipType
   */
  public static RelationshipFluent.RelationshipType type(Class<?> type) {
    Assert.notNull(type, "type must not be null");
    return new RelationshipBuilder(type);
  }

  Class<?> getMainType() {
    return this.mainType;
  }

  Class<?> getRelatedType() {
    return this.relatedType;
  }

  String getRelationshipType() {
    return this.relationshipType;
  }

  Class<?> getThroughType() {
    return this.throughType;
  }

  ToOne getToOne() {
    return this.toOne;
  }

  ToMany getToMany() {
    return this.toMany;
  }

  ToManyThrough getToManyThrough() {
    return this.toManyThrough;
  }

  @Override
  public String toString() {
    return this.mainType.getSimpleName()
        + " "
        + this.relationshipType
        + " "
        + this.relatedType.getSimpleName();
  }

  private static class RelationshipBuilder
      implements RelationshipFluent.RelationshipType,
          RelationshipFluent.ToOne,
          RelationshipFluent.ToMany,
          RelationshipFluent.Populate {
    private final Class<?> mainType;
    private Class<?> relatedType;
    private Class<?> throughType;
    private ToOne toOne;
    private ToMany toMany;
    private ToManyThrough toManyThrough;
    private String relationshipType;

    public RelationshipBuilder(Class<?> mainType) {
      this.mainType = mainType;
    }

    @Override
    public RelationshipFluent.ToOne toOne(Class<?> relatedType) {
      Assert.notNull(relatedType, "relatedType must not be null");
      if (this.mainType == relatedType) {
        throw new IllegalArgumentException("mainType and relatedType cannot be same.");
      }
      this.relatedType = relatedType;
      this.relationshipType = TO_ONE;
      this.toOne = new ToOne(this.mainType, relatedType);
      return this;
    }

    @Override
    public RelationshipFluent.ToMany toMany(Class<?> relatedType) {
      Assert.notNull(relatedType, "relatedType must not be null");
      if (this.mainType == relatedType) {
        throw new IllegalArgumentException("mainType and relatedType cannot be same.");
      }
      this.relatedType = relatedType;
      this.relationshipType = TO_MANY;
      this.toMany = new ToMany(this.mainType, relatedType);
      return this;
    }

    @Override
    public Populate joinOn(String mainProperty, String relatedProperty) {
      if (this.relationshipType.equals(TO_ONE)) {
        this.toOne.joinOn(mainProperty, relatedProperty);
      } else if (this.relationshipType.equals(TO_MANY)) {
        this.toMany.joinOn(mainProperty, relatedProperty);
      }
      return this;
    }

    @Override
    public Relationship populate(String mainObjPropertyToPopulate) {
      if (this.relationshipType.equals(TO_ONE)) {
        this.toOne.populate(mainObjPropertyToPopulate);
      } else if (this.relationshipType.equals(TO_MANY)) {
        this.toMany.populate(mainObjPropertyToPopulate);
      } else {
        // toManyThrough
        this.toManyThrough.populate(mainObjPropertyToPopulate);
      }
      return new Relationship(this);
    }

    @Override
    public Populate joinOn(JoinProperties joinProperties) {
      if (this.relationshipType.equals(TO_ONE)) {
        this.toOne.joinOn(joinProperties);
      } else if (this.relationshipType.equals(TO_MANY)) {
        this.toMany.joinOn(joinProperties);
      }
      return this;
    }

    @Override
    public RelationshipFluent.Populate through(
        Class<?> throughType,
        JoinProperties mainIdPropertiesToThroughFkProperties,
        JoinProperties relatedIdPropertiesToThroughFkProperties) {
      this.toMany = null;
      this.throughType = throughType;
      this.relationshipType = TO_MANY_THROUGH;
      this.toManyThrough = new ToManyThrough(this.mainType, this.relatedType);
      this.toManyThrough.through(
          throughType,
          mainIdPropertiesToThroughFkProperties,
          relatedIdPropertiesToThroughFkProperties);
      return this;
    }

    /**
     * @deprecated
     */
    @Override
    @Deprecated(since = "2.7.0", forRemoval = true)
    public RelationshipFluent.Populate through(
        Class<?> throughType, String throughFkToMainId, String throughFkToRelatedId) {
      this.toMany = null;
      this.throughType = throughType;
      this.relationshipType = TO_MANY_THROUGH;
      this.toManyThrough = new ToManyThrough(this.mainType, this.relatedType);
      this.toManyThrough.through(throughType, throughFkToMainId, throughFkToRelatedId);
      return this;
    }
  }
}
