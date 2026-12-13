/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module org.lattejava.fusionauth;
import module org.testng;

import static org.testng.Assert.*;

public class FormTest extends BaseFunctionalTest {
  @Test
  public void field_generatedId() {
    // Use case: a form field created without an Id gets one from the server, along with the default control and type.
    expect(client.createFormField(request(field(unique("field")))).field())
        .hasElement(FormField::id)
        .hasValue(FormField::control, FormControl.text)
        .hasValue(FormField::type, FormDataType.string)
        .hasValue(FormField::required, false);
  }

  @Test
  public void field_inUse() {
    // Use case: a form field that a form still uses cannot be deleted, and the refusal names the field Id.
    FormField field = client.createFormField(request(field(unique("field")))).field();
    client.createForm(request(form(unique("form"), field)));

    expectError(() -> client.deleteFormFieldWithId(field.id()))
        .hasStatus(400)
        .hasFieldError("fieldId");
  }

  @Test
  public void field_lifecycle() {
    // Use case: a form field is created with a chosen Id, read, replaced, patched, found in the full listing, and
    // deleted, after which it can no longer be read.
    UUID id = UUID.randomUUID();
    String name = unique("field");

    expect(client.createFormFieldWithId(id, request(field(name))).field())
        .hasValue(FormField::id, id)
        .hasValue(FormField::name, name)
        .hasValue(FormField::key, key(name))
        .hasElement(FormField::insertInstant)
        .isEmpty(FormField::options);
    expect(client.retrieveFormFieldWithId(id).field())
        .hasValue(FormField::name, name);

    // Replace, then patch a single field
    String renamed = unique("field");
    var replacement = FormField.builder().name(renamed).key(key(name)).control(FormControl.textarea).build();
    expect(client.updateFormFieldWithId(id, request(replacement)).field())
        .hasValue(FormField::name, renamed)
        .hasValue(FormField::control, FormControl.textarea);
    expect(client.patchFormFieldWithId(id, request(FormField.builder().required(true).build())).field())
        .hasValue(FormField::name, renamed)
        .hasValue(FormField::required, true);

    // Find it in the full listing, next to the built-in fields
    assertTrue(client.retrieveFormFieldsWithId().fields().stream().anyMatch(field -> id.equals(field.id())));

    assertEquals(client.deleteFormFieldWithId(id), 200);
    assertNull(client.retrieveFormFieldWithId(id));
  }

  @Test
  public void form_generatedId() {
    // Use case: a form created without an Id gets one from the server, and its step defaults to collecting data.
    FormField field = client.createFormField(request(field(unique("field")))).field();

    expect(client.createForm(request(form(unique("form"), field))).form())
        .hasElement(Form::id)
        .hasValue(Form::type, FormType.adminUser)
        .hasValue(form -> form.steps().getFirst().type(), FormStepType.collectData);
  }

  @Test
  public void form_lifecycle() {
    // Use case: a form is created with a chosen Id, read, replaced with a second step, patched, found in the full
    // listing, and deleted, after which it can no longer be read.
    FormField first = client.createFormField(request(field(unique("field")))).field();
    FormField second = client.createFormField(request(field(unique("field")))).field();
    UUID id = UUID.randomUUID();
    String name = unique("form");

    expect(client.createFormWithId(id, request(form(name, first))).form())
        .hasValue(Form::id, id)
        .hasValue(Form::name, name)
        .hasValue(Form::type, FormType.adminUser)
        .hasValue(form -> form.steps().getFirst().fields(), List.of(first.id()))
        .hasElement(Form::insertInstant);
    expect(client.retrieveFormWithId(id).form())
        .hasValue(Form::name, name);

    // Replace, then patch a single field
    String renamed = unique("form");
    var replacement = Form.builder().name(renamed).type(FormType.adminUser).steps(List.of(step(first), step(second))).build();
    expect(client.updateFormWithId(id, request(replacement)).form())
        .hasValue(Form::name, renamed)
        .hasValue(form -> form.steps().size(), 2);
    expect(client.patchFormWithId(id, request(Form.builder().data(Map.of("tier", "gold")).build())).form())
        .hasValue(Form::name, renamed)
        .isNotEmpty(Form::data);

    // Find it in the full listing, next to the built-in forms
    assertTrue(client.retrieveFormsWithId().forms().stream().anyMatch(form -> id.equals(form.id())));

    assertEquals(client.deleteFormWithId(id), 200);
    assertNull(client.retrieveFormWithId(id));
  }

  @Test
  public void form_stepsRequired() {
    // Use case: creating a form with no steps is refused as a validation failure that names the missing steps.
    expectError(() -> client.createForm(request(Form.builder().name(unique("form")).build())))
        .hasStatus(400)
        .hasFieldError("form.steps");
  }

  /**
   * A text field stored under its own key in the user's data.
   */
  private static FormField field(String name) {
    return FormField.builder().name(name).key(key(name)).build();
  }

  /**
   * An admin user form, which has no required fields, with one step holding the given fields.
   */
  private static Form form(String name, FormField... fields) {
    return Form.builder().name(name).type(FormType.adminUser).steps(List.of(step(fields))).build();
  }

  /**
   * A custom key in the user's data, which may not contain the dashes a unique name has.
   */
  private static String key(String name) {
    return "user.data." + name.replace("-", "");
  }

  private static FormRequest request(Form form) {
    return FormRequest.builder().form(form).build();
  }

  private static FormFieldRequest request(FormField field) {
    return FormFieldRequest.builder().field(field).build();
  }

  private static FormStep step(FormField... fields) {
    return FormStep.builder().fields(Arrays.stream(fields).map(FormField::id).toList()).build();
  }
}
