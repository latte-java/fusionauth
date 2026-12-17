/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.IntrospectResponseJSON;

@JSON
public record IntrospectResponse(
    Boolean active,
    UUID applicationId,
    Object aud,
    @JSONField(instant = InstantFormat.EPOCH_SECONDS) Instant auth_time,
    String authenticationType,
    String email,
    Boolean email_verified,
    @JSONField(instant = InstantFormat.EPOCH_SECONDS) Instant exp,
    List<String> gty,
    @JSONField(instant = InstantFormat.EPOCH_SECONDS) Instant iat,
    String iss,
    String jti,
    @JSONField(instant = InstantFormat.EPOCH_SECONDS) Instant nbf,
    @JSONCatchAll Map<String, Object> otherClaims,
    String preferred_username,
    List<String> roles,
    String scope,
    UUID sid,
    String sub,
    UUID tid,
    String tty) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return IntrospectResponseJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return IntrospectResponseJSON.toJSONBytes(this);
  }
  
  public static IntrospectResponse fromJSON(String json) {
    return IntrospectResponseJSON.fromJSON(json);
  }
  
  public static IntrospectResponse fromJSONBytes(byte[] json) {
    return IntrospectResponseJSON.fromJSON(json);
  }

  public static final class Builder {
    private Boolean active;
    private UUID applicationId;
    private Object aud;
    private Instant auth_time;
    private String authenticationType;
    private String email;
    private Boolean email_verified;
    private Instant exp;
    private List<String> gty;
    private Instant iat;
    private String iss;
    private String jti;
    private Instant nbf;
    private Map<String, Object> otherClaims;
    private String preferred_username;
    private List<String> roles;
    private String scope;
    private UUID sid;
    private String sub;
    private UUID tid;
    private String tty;
    public Builder active(Boolean active) { this.active = active; return this; }
    public Builder applicationId(UUID applicationId) { this.applicationId = applicationId; return this; }
    public Builder aud(Object aud) { this.aud = aud; return this; }
    public Builder auth_time(Instant auth_time) { this.auth_time = auth_time; return this; }
    public Builder authenticationType(String authenticationType) { this.authenticationType = authenticationType; return this; }
    public Builder email(String email) { this.email = email; return this; }
    public Builder email_verified(Boolean email_verified) { this.email_verified = email_verified; return this; }
    public Builder exp(Instant exp) { this.exp = exp; return this; }
    public Builder gty(List<String> gty) { this.gty = gty; return this; }
    public Builder iat(Instant iat) { this.iat = iat; return this; }
    public Builder iss(String iss) { this.iss = iss; return this; }
    public Builder jti(String jti) { this.jti = jti; return this; }
    public Builder nbf(Instant nbf) { this.nbf = nbf; return this; }
    public Builder otherClaims(Map<String, Object> otherClaims) { this.otherClaims = otherClaims; return this; }
    public Builder preferred_username(String preferred_username) { this.preferred_username = preferred_username; return this; }
    public Builder roles(List<String> roles) { this.roles = roles; return this; }
    public Builder scope(String scope) { this.scope = scope; return this; }
    public Builder sid(UUID sid) { this.sid = sid; return this; }
    public Builder sub(String sub) { this.sub = sub; return this; }
    public Builder tid(UUID tid) { this.tid = tid; return this; }
    public Builder tty(String tty) { this.tty = tty; return this; }
    public IntrospectResponse build() { return new IntrospectResponse(active, applicationId, aud, auth_time, authenticationType, email, email_verified, exp, gty, iat, iss, jti, nbf, otherClaims, preferred_username, roles, scope, sid, sub, tid, tty); }
  }
}
