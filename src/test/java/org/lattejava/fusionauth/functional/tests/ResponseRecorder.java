/*
 * Copyright (c) 2026 The Latte Project
 * SPDX-License-Identifier: MIT
 */
package org.lattejava.fusionauth.functional.tests;

import module java.base;
import module java.net.http;

/**
 * An {@link HttpClient} that sends through the JDK client and records the body of every successful response in
 * {@code build/functional-responses.tsv}, one line per response: method, path, status and body, separated by tabs.
 * {@code src/test/fusionauth/responses.rb} then checks each body against the spec, which finds a member the spec types
 * wrong or leaves out even when no test asserts on it.
 */
public final class ResponseRecorder extends HttpClient {
  private static final Path FILE = Path.of("build", "functional-responses.tsv");

  static {
    try {
      Files.createDirectories(FILE.getParent());
      Files.deleteIfExists(FILE);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private final HttpClient delegate = HttpClient.newHttpClient();

  private static synchronized void record(HttpRequest request, HttpResponse<?> response) {
    if (response.statusCode() / 100 != 2 || !(response.body() instanceof String body) || body.isEmpty()) {
      return;
    }

    // A JSON body has line breaks only as whitespace between tokens, so flattening them keeps one response per line
    String line = request.method() + "\t" + request.uri().getRawPath() + "\t" + response.statusCode() + "\t"
        + body.replace('\n', ' ').replace('\r', ' ') + "\n";
    try {
      Files.writeString(FILE, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @Override
  public Optional<Authenticator> authenticator() {
    return delegate.authenticator();
  }

  @Override
  public Optional<Duration> connectTimeout() {
    return delegate.connectTimeout();
  }

  @Override
  public Optional<CookieHandler> cookieHandler() {
    return delegate.cookieHandler();
  }

  @Override
  public Optional<Executor> executor() {
    return delegate.executor();
  }

  @Override
  public Redirect followRedirects() {
    return delegate.followRedirects();
  }

  @Override
  public Optional<ProxySelector> proxy() {
    return delegate.proxy();
  }

  @Override
  public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler)
      throws IOException, InterruptedException {
    HttpResponse<T> response = delegate.send(request, handler);
    record(request, response);
    return response;
  }

  @Override
  public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
    throw new UnsupportedOperationException("The client sends synchronously");
  }

  @Override
  public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler,
                                                          HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
    throw new UnsupportedOperationException("The client sends synchronously");
  }

  @Override
  public SSLContext sslContext() {
    return delegate.sslContext();
  }

  @Override
  public SSLParameters sslParameters() {
    return delegate.sslParameters();
  }

  @Override
  public Version version() {
    return delegate.version();
  }
}
