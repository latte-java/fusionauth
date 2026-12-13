/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.SubjectTokenInfoJSON;

@JSON
public record SubjectTokenInfo(
    String iss,
    String jti,
    String sub,
    String type,
    SubjectTokenValidationStatus validationStatus) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return SubjectTokenInfoJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return SubjectTokenInfoJSON.toJSONBytes(this);
  }
  
  public static SubjectTokenInfo fromJSON(String json) {
    return SubjectTokenInfoJSON.fromJSON(json);
  }
  
  public static SubjectTokenInfo fromJSONBytes(byte[] json) {
    return SubjectTokenInfoJSON.fromJSON(json);
  }

  public static final class Builder {
    private String iss;
    private String jti;
    private String sub;
    private String type;
    private SubjectTokenValidationStatus validationStatus;
    public Builder iss(String iss) { this.iss = iss; return this; }
    public Builder jti(String jti) { this.jti = jti; return this; }
    public Builder sub(String sub) { this.sub = sub; return this; }
    public Builder type(String type) { this.type = type; return this; }
    public Builder validationStatus(SubjectTokenValidationStatus validationStatus) { this.validationStatus = validationStatus; return this; }
    public SubjectTokenInfo build() { return new SubjectTokenInfo(iss, jti, sub, type, validationStatus); }
  }
}
