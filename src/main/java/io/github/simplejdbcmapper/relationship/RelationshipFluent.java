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

/** The relationship fluent api interface. */
public interface RelationshipFluent {
  /** The relationship type interface. */
  interface RelationshipType {
    /**
     * A toOne relationship.
     *
     * @param relatedType the related type
     * @return ToOne
     */
    ToOne toOne(Class<?> relatedType);

    /**
     * A toMany relationship.
     *
     * @param relatedType the related type
     * @return ToMany
     */
    ToMany toMany(Class<?> relatedType);
  }

  /** The toOne interface. */
  interface ToOne {
    /**
     * The property of each entity whose values need to be matched to populate the toOne
     * relationship. The java type of both the properties have to be exactly the same.
     *
     * @param mainProperty The main object property name whose value needs to be matched
     * @param relatedProperty The related object property name whose value needs to be matched
     * @return Populate
     */
    Populate joinOn(String mainProperty, String relatedProperty);

    /**
     * The properties of each entity whose values need to be matched to populate the toOne
     * relationship. The java type of the corresponding properties have to be the same.
     *
     * <p>See {@link JoinProperties}. It supports composite keys.
     *
     * @param mainPropertiesToRelatedProperties The main object property names and the corresponding
     *     related object property names whose values need to be matched.
     * @return Populate
     * @since 2.7.0
     */
    Populate joinOn(JoinProperties mainPropertiesToRelatedProperties);
  }

  /** The toMany interface. */
  interface ToMany {
    /**
     * The property of each entity whose values need be matched to populate the toMany relationship.
     * The java type of both the properties have to be exactly the same.
     *
     * @param mainIdProperty The main object id property name whose value needs to be matched
     * @param relatedFkProperty The related object property name whose value needs to be matched
     * @return Populate
     */
    Populate joinOn(String mainIdProperty, String relatedFkProperty);

    /**
     * The properties on each entity whose values should be matched to populate the toMany
     * relationship.The java type of the corresponding properties have to be the same.
     *
     * <p>See {@link JoinProperties}. It supports composite keys.
     *
     * @param mainIdPropertiesToRelatedFkProperties. The main object id property names and the
     *     corresponding related objects foreign key property names whose values need to be matched.
     * @return Populate
     * @since 2.7.0
     */
    Populate joinOn(JoinProperties mainIdPropertiesToRelatedFkProperties);

    /**
     * @deprecated Instead use {@link #through(Class, JoinProperties, JoinProperties)} The 'through'
     *     information when defining a toMany relationship through an intermediate table (one side
     *     of many to many).
     * @param throughType The intermediate type
     * @param throughFkToMainId the through object foreign key property that matches the main
     *     object's id
     * @param throughFkToRelatedId The through object foreign key property that matches the related
     *     object's id
     * @return Populate
     */
    @Deprecated(since = "2.7.0", forRemoval = true)
    Populate through(Class<?> throughType, String throughFkToMainId, String throughFkToRelatedId);

    /**
     * Define a toMany relationship through an intermediate class (one side of many to many
     * relationship). Supports composite keys.
     *
     * <p>For more details see the <a href=
     * "https://github.com/spring-jdbc-crud/simplejdbcmapper#composite-id-support">documentation</a>
     *
     * @param throughType The intermediate through type
     * @param mainIdPropertiesToThroughFkProperties The main object id property names and the
     *     corresponding through object's foreign key property names whose values need to be
     *     matched.
     * @param relatedIdPropertiesToThroughFkProperties The related object id property names and the
     *     corresponding through object's foreign key property names whose values need to be
     *     matched.
     * @return Populate
     * @since 2.7.0
     */
    Populate through(
        Class<?> throughType,
        JoinProperties mainIdPropertiesToThroughFkProperties,
        JoinProperties relatedIdPropertiesToThroughFkProperties);
  }

  /** The populate interface. */
  interface Populate {
    /**
     * The property to populate on the main object.
     *
     * @param mainObjPropertyToPopulate the target property on the main object that needs to be
     *     populated.
     * @return Relationship
     */
    Relationship populate(String mainObjPropertyToPopulate);
  }
}
