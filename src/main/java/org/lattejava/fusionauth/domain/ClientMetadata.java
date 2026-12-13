/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.domain;

import module java.base;
import module org.lattejava.json;

import org.lattejava.fusionauth.domain.internal.ClientMetadataJSON;

@JSON
public record ClientMetadata(
    String clientId,
    String clientIdHost,
    String clientIdPath,
    String clientName,
    String clientUri,
    String clientUriHost,
    String clientUriPath,
    List<String> redirectUris) {
  public static Builder builder() { return new Builder(); }

  public String toJSON() {
    return ClientMetadataJSON.toJSON(this);
  }
  
  public byte[] toJSONBytes() {
    return ClientMetadataJSON.toJSONBytes(this);
  }
  
  public static ClientMetadata fromJSON(String json) {
    return ClientMetadataJSON.fromJSON(json);
  }
  
  public static ClientMetadata fromJSONBytes(byte[] json) {
    return ClientMetadataJSON.fromJSON(json);
  }

  public static final class Builder {
    private String clientId;
    private String clientIdHost;
    private String clientIdPath;
    private String clientName;
    private String clientUri;
    private String clientUriHost;
    private String clientUriPath;
    private List<String> redirectUris;
    public Builder clientId(String clientId) { this.clientId = clientId; return this; }
    public Builder clientIdHost(String clientIdHost) { this.clientIdHost = clientIdHost; return this; }
    public Builder clientIdPath(String clientIdPath) { this.clientIdPath = clientIdPath; return this; }
    public Builder clientName(String clientName) { this.clientName = clientName; return this; }
    public Builder clientUri(String clientUri) { this.clientUri = clientUri; return this; }
    public Builder clientUriHost(String clientUriHost) { this.clientUriHost = clientUriHost; return this; }
    public Builder clientUriPath(String clientUriPath) { this.clientUriPath = clientUriPath; return this; }
    public Builder redirectUris(List<String> redirectUris) { this.redirectUris = redirectUris; return this; }
    public ClientMetadata build() { return new ClientMetadata(clientId, clientIdHost, clientIdPath, clientName, clientUri, clientUriHost, clientUriPath, redirectUris); }
  }
}
