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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.util.StringUtils;

/**
 * Join properties that can handle single and composite keys.
 *
 * @author Antony Joseph
 * @since 2.7.0
 */
public class JoinProperties {
  // order is important when creating the join keys for relationships
  private final Map<String, String> values = new LinkedHashMap<>();

  /**
   * Initialize JoinProperties with property names.
   *
   * @param leftProperty the left property name whose value that needs to be matched e.g., main
   *     object id.
   * @param rightProperty the right property name whose value that needs to be matched e.g., related
   *     object fk.
   * @see #add(String, String)
   */
  public JoinProperties(String leftProperty, String rightProperty) {
    add(leftProperty, rightProperty);
  }

  /**
   * Add JoinProperties
   *
   * @param leftProperty the left property name whose value that needs to be matched e.g., main
   *     object id.
   * @param rightProperty the right property name whose value that needs to be matched e.g., related
   *     object fk.
   * @return JoinProperties
   * @see #add(String, String)
   */
  public JoinProperties add(String leftProperty, String rightProperty) {
    if (!StringUtils.hasText(leftProperty)) {
      throw new IllegalArgumentException("leftProperty cannot be null or blank");
    }
    if (!StringUtils.hasText(rightProperty)) {
      throw new IllegalArgumentException("rightProperty cannot be null or blank");
    }
    checkDuplicates(leftProperty, rightProperty);
    this.values.put(leftProperty, rightProperty);
    return this;
  }

  /**
   * Returns true/false depending on if the JoinProperties has any values
   *
   * @return true/false
   */
  public boolean hasValues() {
    return !this.values.isEmpty();
  }

  /**
   * Expose the current join properties as read only Map
   *
   * @return map of join properties
   */
  public Map<String, String> getValues() {
    return Collections.unmodifiableMap(this.values);
  }

  private void checkDuplicates(String leftProperty, String rightProperty) {
    for (Map.Entry<String, String> entry : this.values.entrySet()) {
      if (entry.getKey().equals(leftProperty)) {
        throw new IllegalArgumentException("duplicate leftProperty " + leftProperty);
      }
      if (entry.getValue().equals(rightProperty)) {
        throw new IllegalArgumentException("duplicate rightProperty " + rightProperty);
      }
    }
  }
}
