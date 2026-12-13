/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;

import static org.testng.Assert.*;

/**
 * Fluent assertions on a record the client returned. The method names follow the body asserters in Latte Web
 * ({@code hasElement}, {@code hasNoElement}, {@code hasValue}, {@code isEmpty}), with an accessor in place of a JSON
 * Pointer. Start a chain with {@link BaseFunctionalTest#expect}.
 *
 * <pre>{@code
 * expect(client.retrieveGroupWithId(id).group())
 *     .hasValue(Group::name, name)
 *     .hasElement(Group::insertInstant)
 *     .isEmpty(Group::roles);
 * }</pre>
 */
public class RecordAsserter<T> {
  private final T actual;

  public RecordAsserter(T actual) {
    assertNotNull(actual, "The client returned nothing");
    this.actual = actual;
  }

  /**
   * Asserts that the member does not have the given value.
   */
  public <V> RecordAsserter<T> doesNotHaveValue(Function<T, V> member, V unexpected) {
    assertNotEquals(member.apply(actual), unexpected);
    return this;
  }

  /**
   * Asserts that the whole record equals the expected one.
   */
  public RecordAsserter<T> equalTo(T expected) {
    assertEquals(actual, expected);
    return this;
  }

  /**
   * Asserts that the member is present, whatever its value. Use it for values the server chooses.
   */
  public RecordAsserter<T> hasElement(Function<T, ?> member) {
    assertNotNull(member.apply(actual));
    return this;
  }

  /**
   * Asserts that the member is absent.
   */
  public RecordAsserter<T> hasNoElement(Function<T, ?> member) {
    assertNull(member.apply(actual));
    return this;
  }

  /**
   * Asserts that the member has the expected value.
   */
  public <V> RecordAsserter<T> hasValue(Function<T, V> member, V expected) {
    assertEquals(member.apply(actual), expected);
    return this;
  }

  /**
   * Asserts that a string, collection, or map member is absent or has nothing in it.
   */
  public RecordAsserter<T> isEmpty(Function<T, ?> member) {
    assertEquals(size(member.apply(actual)), 0);
    return this;
  }

  /**
   * Asserts that a string, collection, or map member has something in it.
   */
  public RecordAsserter<T> isNotEmpty(Function<T, ?> member) {
    assertNotEquals(size(member.apply(actual)), 0);
    return this;
  }

  private static int size(Object value) {
    return switch (value) {
      case null -> 0;
      case CharSequence text -> text.length();
      case Collection<?> collection -> collection.size();
      case Map<?, ?> map -> map.size();
      default -> throw new AssertionError("Type [" + value.getClass().getSimpleName() + "] cannot be empty or not empty");
    };
  }
}
