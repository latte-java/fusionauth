/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.UserinfoResponseJSON;

@JSON
public record UserinfoResponse(
    UUID applicationId,
    String birthdate,
    String email,
    Boolean email_verified,
    String family_name,
    String given_name,
    String middle_name,
    String name,
    String phone_number,
    Boolean phone_number_verified,
    String picture,
    String preferred_username,
    List<String> roles,
    UUID sub,
    UUID tid) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return UserinfoResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return UserinfoResponseJSON.toJSONBytes(this);
  }
  
  public static UserinfoResponse fromJSON(String json) {
    return UserinfoResponseJSON.fromJSON(json);
  }
  
  public static UserinfoResponse fromJSONBytes(byte[] json) {
    return UserinfoResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private UUID applicationId;
    private String birthdate;
    private String email;
    private Boolean email_verified;
    private String family_name;
    private String given_name;
    private String middle_name;
    private String name;
    private String phone_number;
    private Boolean phone_number_verified;
    private String picture;
    private String preferred_username;
    private List<String> roles;
    private UUID sub;
    private UUID tid;
    public Builder applicationId(UUID applicationId) { this.applicationId = applicationId; return this; }
    public Builder birthdate(String birthdate) { this.birthdate = birthdate; return this; }
    public Builder email(String email) { this.email = email; return this; }
    public Builder email_verified(Boolean email_verified) { this.email_verified = email_verified; return this; }
    public Builder family_name(String family_name) { this.family_name = family_name; return this; }
    public Builder given_name(String given_name) { this.given_name = given_name; return this; }
    public Builder middle_name(String middle_name) { this.middle_name = middle_name; return this; }
    public Builder name(String name) { this.name = name; return this; }
    public Builder phone_number(String phone_number) { this.phone_number = phone_number; return this; }
    public Builder phone_number_verified(Boolean phone_number_verified) { this.phone_number_verified = phone_number_verified; return this; }
    public Builder picture(String picture) { this.picture = picture; return this; }
    public Builder preferred_username(String preferred_username) { this.preferred_username = preferred_username; return this; }
    public Builder roles(List<String> roles) { this.roles = roles; return this; }
    public Builder sub(UUID sub) { this.sub = sub; return this; }
    public Builder tid(UUID tid) { this.tid = tid; return this; }
    public UserinfoResponse build() { return new UserinfoResponse(applicationId, birthdate, email, email_verified, family_name, given_name, middle_name, name, phone_number, phone_number_verified, picture, preferred_username, roles, sub, tid); }
  }
}
