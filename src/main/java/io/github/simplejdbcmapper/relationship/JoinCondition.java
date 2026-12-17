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
 * A join condition that can handle single and composite key matches for relationship processing.
 *
 * @author Antony Joseph
 * @since 2.7.0
 */
public class JoinCondition {
  // order is important when creating the join keys for relationships
  private final Map<String, String> values = new LinkedHashMap<>();

  /** Create an empty JoinCondition, with values to be added via {@code add}. */
  public JoinCondition() {}

  /**
   * Initialize a JoinCondition with values.
   *
   * @param leftOperand the property name of left operand that needs to be matched
   * @param rightOperand the property name of the right operand that needs to be matched
   * @see #add(String, String)
   */
  public JoinCondition(String leftOperand, String rightOperand) {
    add(leftOperand, rightOperand);
  }

  /**
   * Add a JoinCondition
   *
   * @param leftOperand the property name of left operand that needs to be matched e.g., main object
   *     id.
   * @param rightOperand the property name of the right operand that needs to be matched e.g.,
   *     related object id.
   * @see #add(String, String)
   */
  public JoinCondition add(String leftOperand, String rightOperand) {
    if (!StringUtils.hasText(leftOperand)) {
      throw new IllegalArgumentException("leftOperand cannot be null or blank");
    }
    if (!StringUtils.hasText(rightOperand)) {
      throw new IllegalArgumentException("rightOperand cannot be null or blank");
    }
    checkDuplicates(leftOperand, rightOperand);
    this.values.put(leftOperand, rightOperand);
    return this;
  }

  /** returns true/false depending on if the JoinCondition has any values */
  public boolean hasValues() {
    return !this.values.isEmpty();
  }

  /** Expose the current JoinCondition properties as read-only Map. */
  public Map<String, String> getValues() {
    return Collections.unmodifiableMap(this.values);
  }

  private void checkDuplicates(String leftOperand, String rightOperand) {
    for (Map.Entry<String, String> entry : this.values.entrySet()) {
      if (entry.getKey().equals(leftOperand)) {
        throw new IllegalArgumentException("duplicate leftOperand " + leftOperand);
      }
      if (entry.getValue().equals(rightOperand)) {
        throw new IllegalArgumentException("duplicate rightOperand " + rightOperand);
      }
    }
  }
}
