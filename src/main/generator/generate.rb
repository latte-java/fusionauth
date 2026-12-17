#!/usr/bin/env ruby
# frozen_string_literal: true
#
# Copyright (c) 2026 The Latte Project
# SPDX-License-Identifier: MIT
#
# FusionAuth client generator. Regenerates org.lattejava.fusionauth from
# src/main/openapi.yaml per src/main/generator/README.md.
#
# Usage (from repo root):
#   ruby src/main/generator/generate.rb enums     # write domain enums
#   ruby src/main/generator/generate.rb records   # write domain records + IdentityProviderField
#   ruby src/main/generator/generate.rb client    # inject FusionAuthClient methods between markers
#   ruby src/main/generator/generate.rb all        # all of the above
#
# Deterministic; safe to re-run (overwrites generated files). Hand-written client
# helpers (execute/executeVoid/send/encode/query/queryList/error + constructors) are
# the contract and are never touched — only the GENERATED METHODS block is rewritten.

require 'yaml'
require 'set'

ROOT   = File.expand_path('../../../..', __FILE__)
SPEC   = File.join(ROOT, 'src/main/openapi.yaml')
DOMAIN = File.join(ROOT, 'src/main/java/org/lattejava/fusionauth/domain')
CLIENT = File.join(ROOT, 'src/main/java/org/lattejava/fusionauth/FusionAuthClient.java')

HEADER = <<~H
  /*
   * Copyright (c) 2026 The Latte Project
   * SPDX-License-Identifier: MIT
   */
H

SPEC_DOC = YAML.load_file(SPEC)
SCHEMAS  = SPEC_DOC['components']['schemas']
PATHS    = SPEC_DOC['paths']

# ---- form request bodies -----------------------------------------------------
# An operation whose body is application/x-www-form-urlencoded takes a request record like any other body operation.
# The spec declares these bodies inline, so a schema is synthesized for each one, named after the operation
# (createDevice_authorize -> CreateDeviceAuthorizeRequest), and emitted with the rest of the domain records.
FORM = 'application/x-www-form-urlencoded'

def form_schema(op)
  schema = op.dig('requestBody', 'content', FORM, 'schema')
  schema if schema && (schema['$ref'] || schema['properties'])
end

def form_request_name(op)
  schema = form_schema(op)
  return schema['$ref'].split('/').last if schema['$ref']
  op['operationId'].split('_').map { |part| part[0].upcase + part[1..-1] }.join + 'Request'
end

PATHS.each_value do |item|
  item.each_value do |op|
    next unless op.is_a?(Hash) && op['operationId'] && (schema = form_schema(op)) && !schema['$ref']
    name = form_request_name(op)
    abort "form request name [#{name}] for [#{op['operationId']}] collides with a schema" if SCHEMAS.key?(name)
    SCHEMAS[name] = { 'type' => 'object', 'properties' => schema['properties'] }
  end
end

# ---- schema classification ---------------------------------------------------
# An enum schema becomes a Java enum only when every value is a legal constant name, because the JSON processor maps
# enums by constant name. One with any other value (GrantType's urn:ietf:params:oauth:grant-type:device_code) becomes a
# class of String constants instead, and everything that refers to it is typed String.
#
# An integer enum schema (CoseAlgorithmIdentifier) names its values in `x-enum-varnames`. It becomes a value record with
# one constant per name. Everything that refers to it stays typed Integer, so a value the spec does not list still reads,
# and a record with such a member also gets an accessor and a builder method that use the named type.
ALL_ENUMS = SCHEMAS.select { |_, v| v.is_a?(Hash) && v['enum'] }
INT_ENUM_NAMES = ALL_ENUMS.select { |_, v| v['type'] == 'integer' }.keys.to_set
STRING_ENUM_NAMES = ALL_ENUMS.reject { |n, v|
  INT_ENUM_NAMES.include?(n) || v['enum'].all? { |c| c.to_s =~ /\A[A-Za-z_][A-Za-z0-9_]*\z/ }
}.keys.to_set
ENUM_NAMES = ALL_ENUMS.keys.to_set - STRING_ENUM_NAMES - INT_ENUM_NAMES

# The constant for a wire value: the value itself when it is an identifier, else its last colon-separated segment with
# every other character turned into an underscore.
def string_constant_name(value)
  value.to_s.split(':').last.gsub(/[^A-Za-z0-9_]/, '_')
end

# Unions: a schema with `oneOf` and a `discriminator` becomes a sealed interface that its subtypes implement, and the
# discriminator property is written and read by the JSON machinery instead of being a record component.
UNIONS = SCHEMAS.select { |_, v| v.is_a?(Hash) && v['oneOf'] && v['discriminator'] }
# subtype schema name -> [union name, discriminator wire value]
UNION_OF = {}
UNIONS.each do |union, schema|
  schema['discriminator']['mapping'].each do |wire, ref|
    subtype = ref.split('/').last
    abort "schema [#{subtype}] belongs to two unions" if UNION_OF.key?(subtype)
    UNION_OF[subtype] = [union, wire]
  end
end

# Alias schemas: mapped to JDK types, never emitted as files.
# ZonedDateTime -> Instant (+ instant annotation); LocalDate -> java.time.LocalDate;
# Locale -> String; ZoneId -> String.
ALIASES = %w[ZonedDateTime LocalDate Locale ZoneId].to_set

# Map schemas: an object with no properties of its own and a declared value type (LocalizedStrings, HTTPHeaders). They
# are never emitted as files; whatever refers to one is typed as the map.
MAP_SCHEMAS = SCHEMAS.select { |_, v|
  v.is_a?(Hash) && v['type'] == 'object' && (v['properties'] || {}).empty? && v['additionalProperties'].is_a?(Hash)
}.keys.to_set

def record_name?(name)
  return false if MAP_SCHEMAS.include?(name)
  return false if ENUM_NAMES.include?(name)
  return false if STRING_ENUM_NAMES.include?(name)
  return false if INT_ENUM_NAMES.include?(name)
  return false if ALIASES.include?(name)
  return false if UNIONS.key?(name)
  true
end

# ---- type mapping (rulebook, json 0.4.0) -------------------------------------
# Returns [java_type_string, instant_format] for a property schema node. The format is nil for anything but an Instant,
# :millis for a ZonedDateTime (FusionAuth sends those as epoch milliseconds), and :seconds for an integer marked
# `x-epoch-seconds`, which is how a JWT carries exp, iat and nbf.
def map_type(node)
  if node.key?('$ref')
    name = node['$ref'].split('/').last
    return ['Instant', :millis] if name == 'ZonedDateTime'
    return ['LocalDate', false] if name == 'LocalDate'
    return ['String', false] if name == 'Locale' || name == 'ZoneId'
    return ['String', false] if STRING_ENUM_NAMES.include?(name)
    return ['Integer', false] if INT_ENUM_NAMES.include?(name)
    return [object_type(SCHEMAS[name]), false] if MAP_SCHEMAS.include?(name)
    return [name, false] # enum, record, or union — all by simple name
  end

  case node['type']
  when 'string'
    fmt = node['format'].to_s.downcase
    [fmt == 'uuid' ? 'UUID' : 'String', false]
  when 'integer'
    return ['Instant', :seconds] if node['x-epoch-seconds']
    [node['format'].to_s.downcase == 'int64' ? 'Long' : 'Integer', false]
  when 'number'
    ['Double', false]
  when 'boolean'
    ['Boolean', false]
  when 'array'
    elem = array_element_type(node['items'])
    coll = node['uniqueItems'] ? 'Set' : 'List'
    ["#{coll}<#{elem}>", false]
  when 'object'
    [object_type(node), false]
  else
    # bare {} or unknown -> free-form
    ['Map<String, Object>', false]
  end
end

# Element type for an array's `items` node. Untyped items ({}) -> String.
def array_element_type(items)
  return 'String' if items.nil? || items.empty?
  if items.key?('$ref')
    name = items['$ref'].split('/').last
    return 'Instant' if name == 'ZonedDateTime'
    return 'LocalDate' if name == 'LocalDate'
    return 'String' if name == 'Locale' || name == 'ZoneId'
    return 'String' if STRING_ENUM_NAMES.include?(name)
    return 'Integer' if INT_ENUM_NAMES.include?(name)
    return name
  end
  case items['type']
  when 'string'  then items['format'].to_s.downcase == 'uuid' ? 'UUID' : 'String'
  when 'integer' then items['format'].to_s.downcase == 'int64' ? 'Long' : 'Integer'
  when 'number'  then 'Double'
  when 'boolean' then 'Boolean'
  else 'String'
  end
end

# Map type for an `object` node (free-form or additionalProperties variants).
def object_type(node)
  ap = node['additionalProperties']
  return 'Map<String, Object>' if ap.nil? || ap == true || (ap.is_a?(Hash) && ap.empty?)
  if ap.key?('$ref')
    name = ap['$ref'].split('/').last
    return 'Map<String, String>' if STRING_ENUM_NAMES.include?(name)
    return 'Map<String, Integer>' if INT_ENUM_NAMES.include?(name)
    return "Map<String, #{name}>"
  end
  case ap['type']
  when 'string' then 'Map<String, String>'
  when 'integer' then 'Map<String, Integer>'
  when 'array'
    items = ap['items']
    if items.nil? || items.empty?
      'Map<String, Object>'            # free-form array values
    else
      coll = ap['uniqueItems'] ? 'Set' : 'List'
      "Map<String, #{coll}<#{array_element_type(items)}>>"  # json 0.4.0: nested collection map value
    end
  else
    'Map<String, Object>'              # additionalProperties {type: object} or other
  end
end

# ---- emit: enums -------------------------------------------------------------
def emit_enum(name)
  consts = SCHEMAS[name]['enum']
  body = +HEADER
  body << "package org.lattejava.fusionauth.domain;\n\n"
  body << "public enum #{name} {\n"
  body << consts.map { |c| "  #{c}" }.join(",\n")
  body << "\n}\n"
  File.write(File.join(DOMAIN, "#{name}.java"), body)
end

# ---- emit: string constants (enum schemas whose values are not Java identifiers) ----
def emit_string_enum(name)
  values = SCHEMAS[name]['enum']
  names = values.map { |v| string_constant_name(v) }
  abort "string enum [#{name}] has two values that map to one constant name" unless names.uniq.size == names.size

  body = +HEADER
  body << "package org.lattejava.fusionauth.domain;\n\n"
  body << "/**\n * Wire values for members that the API types as {@code #{name}}. Those members are {@code String}s.\n */\n"
  body << "public final class #{name} {\n"
  values.zip(names).sort_by { |_, constant| constant }.each do |value, constant|
    body << "  public static final String #{constant} = \"#{value}\";\n\n"
  end
  body << "  private #{name}() {\n  }\n}\n"
  File.write(File.join(DOMAIN, "#{name}.java"), body)
end

# ---- emit: int constants (integer enum schemas, named by x-enum-varnames) ----
def emit_int_enum(name)
  schema = SCHEMAS[name]
  values = schema['enum']
  names = schema['x-enum-varnames'] or abort "integer enum [#{name}] has no x-enum-varnames"
  abort "integer enum [#{name}] has #{values.size} values and #{names.size} names" unless names.size == values.size

  pairs = values.zip(names).sort_by { |_, constant| constant }
  body = +HEADER
  body << "package org.lattejava.fusionauth.domain;\n\n"
  body << "/**\n * A value of {@code #{name}}. The members that hold one are {@code Integer}s, so a value the spec\n"
  body << " * does not list still reads. Each record with such a member has an accessor and a builder method named\n"
  body << " * {@code #{named_accessor(name)}} that use this type.\n */\n"
  body << "public record #{name}(int value) {\n"
  pairs.each { |value, constant| body << "  public static final #{name} #{constant} = new #{name}(#{value});\n\n" }
  body << "  /**\n   * The constant for a listed value, a new instance for any other, or {@code null} for {@code null}.\n   */\n"
  body << "  public static #{name} of(Integer value) {\n"
  body << "    if (value == null) {\n      return null;\n    }\n"
  body << "    return switch (value) {\n"
  pairs.each { |value, constant| body << "      case #{value} -> #{constant};\n" }
  body << "      default -> new #{name}(value);\n    };\n  }\n}\n"
  File.write(File.join(DOMAIN, "#{name}.java"), body)
end

# The accessor and builder method name for a member typed by an integer enum: the type name with a lowercase first letter.
def named_accessor(type)
  type[0].downcase + type[1..]
end

# ---- emit: records (incl. union subtypes) ------------------------------------
# The components of a record: one per schema property, less the discriminator when the record is a union subtype.
def record_components(name)
  props = SCHEMAS[name]['properties'] || {}
  union, = UNION_OF[name]
  props = props.reject { |k, _| k == UNIONS[union]['discriminator']['propertyName'] } if union

  # A property that may take more than one JSON shape (a JWT's aud is a string or an array of strings) cannot be a typed
  # component, because the JSON processor has no member type for "any value". It is left out, so its value lands in the
  # record's catch-all map under its own key.
  mixed = props.select { |_, node| node['oneOf'] }.keys
  unless mixed.empty? || props.any? { |_, node| node['x-catch-all'] }
    abort "schema [#{name}] has multi-shape properties #{mixed} and no x-catch-all property to hold them"
  end
  props = props.reject { |key, _| mixed.include?(key) }

  props.map do |key, node|
    type, instant = map_type(node)
    field = key.gsub(/[^A-Za-z0-9_]/, '') # JSON key -> valid Java identifier
    named = node['$ref']&.split('/')&.last
    named = nil unless INT_ENUM_NAMES.include?(named)
    { field: field, key: key, type: type, instant: instant, catch_all: node['x-catch-all'], named: named }
  end
end

def emit_record(name)
  union, subtype = UNION_OF[name]
  comps = record_components(name)

  b = +HEADER
  b << "package org.lattejava.fusionauth.domain;\n\n"
  b << "import module java.base;\n"
  b << "import module org.lattejava.json;\n\n"
  b << "import org.lattejava.fusionauth.domain.internal.#{name}JSON;\n\n"
  b << "@JSON\n"
  b << "@JSONSubtype(\"#{subtype}\")\n" if subtype
  impl = union ? " implements #{union}" : ""

  if comps.empty?
    b << "public record #{name}()#{impl} {\n"
  else
    b << "public record #{name}(\n"
    lines = comps.map do |c|
      "    #{field_annotation(c)}#{c[:type]} #{c[:field]}"
    end
    b << lines.join(",\n")
    b << ")#{impl} {\n"
  end

  b << "  public static Builder builder() { return new Builder(); }\n\n"
  b << json_methods(name)
  b << "\n"
  named_components(name, comps).each do |c|
    b << "  public #{c[:named]} #{named_accessor(c[:named])}() { return #{c[:named]}.of(#{c[:field]}); }\n\n"
  end
  b << builder_class(name, comps)
  b << "}\n"
  File.write(File.join(DOMAIN, "#{name}.java"), b)
end

# The components typed by an integer enum. Each gets an accessor named for its type, so two of the same type, or one whose
# name a component already has, cannot both be given one.
def named_components(name, comps)
  named = comps.select { |c| c[:named] }
  accessors = named.map { |c| named_accessor(c[:named]) }
  if accessors.uniq.size != accessors.size || accessors.any? { |a| comps.any? { |c| c[:field] == a } }
    abort "schema [#{name}] has integer enum members whose accessors #{accessors} collide"
  end
  named
end

def field_annotation(c)
  parts = []
  parts << "name = \"#{c[:key]}\"" if c[:field] != c[:key]
  parts << "instant = InstantFormat.#{c[:instant] == :seconds ? 'EPOCH_SECONDS' : 'EPOCH_MILLIS'}" if c[:instant]
  # The catch-all collects every JSON key no other component claims, and writes its entries back at the same level
  catch_all = c[:catch_all] ? '@JSONCatchAll ' : ''
  catch_all + (parts.empty? ? '' : "@JSONField(#{parts.join(', ')}) ")
end

def json_methods(name)
  <<~M.gsub(/^/, '  ')
    public String toJSON() {
      return #{name}JSON.toJSON(this);
    }

    public byte[] toJSONBytes() {
      return #{name}JSON.toJSONBytes(this);
    }

    public static #{name} fromJSON(String json) {
      return #{name}JSON.fromJSON(json);
    }

    public static #{name} fromJSONBytes(byte[] json) {
      return #{name}JSON.fromJSON(json);
    }
  M
end

def builder_class(name, comps)
  b = +"  public static final class Builder {\n"
  comps.each { |c| b << "    private #{c[:type]} #{c[:field]};\n" }
  comps.each do |c|
    b << "    public Builder #{c[:field]}(#{c[:type]} #{c[:field]}) { this.#{c[:field]} = #{c[:field]}; return this; }\n"
  end
  named_components(name, comps).each do |c|
    param = named_accessor(c[:named])
    b << "    public Builder #{param}(#{c[:named]} #{param}) { this.#{c[:field]} = #{param} == null ? null : #{param}.value(); return this; }\n"
  end
  args = comps.map { |c| c[:field] }.join(', ')
  b << "    public #{name} build() { return new #{name}(#{args}); }\n"
  b << "  }\n"
  b
end

# ---- emit: unions (sealed interfaces) ----------------------------------------
# The interface declares an accessor for every component all of its subtypes share, so the common fields (id, name) can
# be read without a cast.
def emit_union(name)
  schema = UNIONS[name]
  subtypes = schema['oneOf'].map { |o| o['$ref'].split('/').last }
  shared = subtypes.map { |subtype| record_components(subtype).map { |c| [c[:field], c[:type]] } }.reduce(:&)

  b = +HEADER
  b << "package org.lattejava.fusionauth.domain;\n\n"
  b << "import module java.base;\n"
  b << "import module org.lattejava.json;\n\n"
  b << "import org.lattejava.fusionauth.domain.internal.#{name}JSON;\n\n"
  b << "@JSON\n@JSONTypeInfo(property = \"#{schema['discriminator']['propertyName']}\")\n"
  b << "public sealed interface #{name}\n"
  b << "    permits " + subtypes.join(",\n            ") + " {\n\n"
  shared.sort.each { |field, type| b << "  #{type} #{field}();\n\n" }
  b << <<~M.gsub(/^/, '  ')
    default String toJSON() {
      return #{name}JSON.toJSON(this);
    }

    default byte[] toJSONBytes() {
      return #{name}JSON.toJSONBytes(this);
    }

    static #{name} fromJSON(String json) {
      return #{name}JSON.fromJSON(json);
    }

    static #{name} fromJSONBytes(byte[] json) {
      return #{name}JSON.fromJSON(json);
    }
  M
  b << "}\n"
  File.write(File.join(DOMAIN, "#{name}.java"), b)
end

# ---- emit: client methods ----------------------------------------------------
# Param order: path -> query -> body -> xFusionAuthTenantId (UUID, last) + no-tenant overload.
# A form body is sent as application/x-www-form-urlencoded, one pair per record component. An operation that declares
# `security: []` is sent without the API key; the OAuth endpoints reject an Authorization header that is not Basic.
# Each id under `x-deprecated-aliases` gets a @Deprecated method with the same signatures that delegates.
def collect_operations
  ops = []
  PATHS.each do |path, item|
    item.each do |method, op|
      next unless %w[get post put patch delete].include?(method)
      next unless op.is_a?(Hash) && op['operationId']
      params = op['parameters'] || []
      path_p = params.select { |p| p['in'] == 'path' }.map do |p|
        { name: p['name'], jtype: param_java_type(p['schema'] || {}) }
      end
      query_p = params.select { |p| p['in'] == 'query' }.map do |p|
        { name: p['name'], jtype: param_java_type(p['schema'] || {}) }
      end
      tenant = params.any? { |p| p['in'] == 'header' && p['name'] == 'X-FusionAuth-TenantId' }
      body = op['requestBody'] && op['requestBody']['content']
      req_type = nil
      if body
        json = body['application/json']
        req_type = json && json['schema'] && json['schema']['$ref'] && json['schema']['$ref'].split('/').last
      end
      form = nil
      if form_schema(op)
        req_type = form_request_name(op)
        form = SCHEMAS[req_type]['properties'].keys.map { |key| [key, key.gsub(/[^A-Za-z0-9_]/, '')] }
      end
      resp = op.dig('responses', '200', 'content', 'application/json', 'schema', '$ref')
      resp_type = resp && resp.split('/').last
      ops << { id: op['operationId'], method: method.upcase, path: path,
               path_p: path_p, query_p: query_p, tenant: tenant, req: req_type, resp: resp_type,
               form: form, anonymous: op['security'] == [], bearer: op['security'] == [{ 'BearerAuth' => [] }], aliases: op['x-deprecated-aliases'] || [] }
    end
  end
  ops
end

# Java type for a path or query parameter, honoring the spec schema type/format exactly:
# array -> List<element>; uuid -> UUID; integer -> Integer/Long; number -> Double; boolean -> Boolean; else String.
def param_java_type(sch)
  case sch['type']
  when 'array'   then "List<#{array_element_type(sch['items'])}>"
  when 'integer' then sch['format'].to_s.downcase == 'int64' ? 'Long' : 'Integer'
  when 'number'  then 'Double'
  when 'boolean' then 'Boolean'
  when 'string'  then sch['format'].to_s.downcase == 'uuid' ? 'UUID' : 'String'
  else 'String'
  end
end

def path_expr(path)
  out = +'"'
  rest = path.dup
  while (m = rest.match(/\{([a-zA-Z0-9_]+)\}/))
    out << m.pre_match << '" + encode(' << m[1] << ') + "'
    rest = m.post_match
  end
  out << rest << '"'
  out.sub!(/ \+ ""\z/, '')
  out.sub!(/\A"" \+ /, '')
  out
end

def method_params(op, with_tenant)
  params = []
  params << 'String encodedJWT' if op[:bearer]
  params.concat(op[:path_p].map { |p| "#{p[:jtype]} #{p[:name]}" })
  op[:query_p].each { |q| params << "#{q[:jtype]} #{q[:name]}" }
  params << "#{op[:req]} request" if op[:req]
  params << 'UUID xFusionAuthTenantId' if op[:tenant] && with_tenant
  params
end

def method_args(op, with_tenant)
  args = []
  args << 'encodedJWT' if op[:bearer]
  args.concat(op[:path_p].map { |p| p[:name] })
  args.concat(op[:query_p].map { |q| q[:name] })
  args << 'request' if op[:req]
  args << 'xFusionAuthTenantId' if op[:tenant] && with_tenant
  args
end

# A deprecated alias: the same signature under the old operation id, delegating to the current one.
def gen_alias(op, name, with_tenant)
  ret = op[:resp] || 'int'
  +"  /**\n   * @deprecated Use {@link #{'#'}#{op[:id]}} instead.\n   */\n  @Deprecated\n" \
    "  public #{ret} #{name}(#{method_params(op, with_tenant).join(', ')}) {\n" \
    "    return #{op[:id]}(#{method_args(op, with_tenant).join(', ')});\n  }\n"
end

def gen_method(op, with_tenant)
  params = method_params(op, with_tenant)
  ret = op[:resp] || 'int'

  if op[:form]
    pe = path_expr(op[:path])
    qpairs = op[:query_p].map { |q| "\"#{q[:name]}\", #{q[:name]}" }.join(', ')
    qexpr = op[:query_p].empty? ? '' : " + query(#{qpairs})"
    pairs = op[:form].map { |key, field| "\"#{key}\", request.#{field}()" }.join(', ')
    call = if op[:resp]
             "executeForm(\"#{op[:method]}\", #{pe}#{qexpr}, form(#{pairs}), #{!op[:anonymous]}, #{op[:resp]}::fromJSON)"
           else
             "executeFormVoid(\"#{op[:method]}\", #{pe}#{qexpr}, form(#{pairs}), #{!op[:anonymous]})"
           end
    return +"  public #{ret} #{op[:id]}(#{params.join(', ')}) {\n    return #{call};\n  }\n"
  end

  if with_tenant || !op[:tenant]
    # canonical body
    pe = path_expr(op[:path])
    # All query params (scalar or List<String>) fold into ONE query(...) call; the helper
    # manages the leading ?/& and expands collection values into repeated params.
    qpairs = op[:query_p].map { |q| "\"#{q[:name]}\", #{q[:name]}" }.join(', ')
    qexpr = op[:query_p].empty? ? '' : " + query(#{qpairs})"
    # A body is optional on some operations (a delete that also accepts one), so a null request sends none.
    body_arg = op[:req] ? 'request == null ? null : request.toJSON()' : 'null'
    tenant_arg = op[:tenant] ? 'xFusionAuthTenantId' : 'null'
    call = if op[:bearer]
             "executeBearer(\"#{op[:method]}\", #{pe}#{qexpr}, encodedJWT, #{body_arg}, #{tenant_arg}, #{op[:resp]}::fromJSON)"
           elsif op[:resp]
             "execute(\"#{op[:method]}\", #{pe}#{qexpr}, #{body_arg}, #{tenant_arg}, #{op[:resp]}::fromJSON)"
           else
             "executeVoid(\"#{op[:method]}\", #{pe}#{qexpr}, #{body_arg}, #{tenant_arg})"
           end
    +"  public #{ret} #{op[:id]}(#{params.join(', ')}) {\n    return #{call};\n  }\n"
  else
    # no-tenant overload delegating with null
    args = method_args(op, false) << 'null'
    +"  public #{ret} #{op[:id]}(#{params.join(', ')}) {\n    return #{op[:id]}(#{args.join(', ')});\n  }\n"
  end
end

def emit_client
  ops = collect_operations
  blocks = ops.map do |op|
    abort "form operation [#{op[:id]}] takes a tenant header, which the form helpers do not send" if op[:form] && op[:tenant]
    abort "bearer operation [#{op[:id]}] must return a body and cannot be form-encoded" if op[:bearer] && (op[:form] || !op[:resp])
    out = gen_method(op, true)
    out << "\n" << gen_method(op, false) if op[:tenant]
    op[:aliases].each do |name|
      out << "\n" << gen_alias(op, name, true)
      out << "\n" << gen_alias(op, name, false) if op[:tenant]
    end
    out
  end
  generated = blocks.join("\n")

  src = File.read(CLIENT)
  start_m = '// ===== GENERATED METHODS START ====='
  end_m   = '// ===== GENERATED METHODS END ====='
  src = src.sub(/(#{Regexp.escape(start_m)}\n).*?(\n[ ]*#{Regexp.escape(end_m)})/m) do
    "#{$1}#{generated}#{$2}"
  end
  File.write(CLIENT, src)
  ops.size
end

# ---- driver ------------------------------------------------------------------
cmd = ARGV[0] || 'all'
case cmd
when 'enums'
  ENUM_NAMES.each { |n| emit_enum(n) }
  STRING_ENUM_NAMES.each { |n| emit_string_enum(n) }
  INT_ENUM_NAMES.each { |n| emit_int_enum(n) }
  puts "enums: #{ENUM_NAMES.size}"
when 'records'
  recs = SCHEMAS.keys.select { |n| record_name?(n) }
  recs.each { |n| emit_record(n) }
  UNIONS.each_key { |n| emit_union(n) }
  puts "records: #{recs.size}, unions: #{UNIONS.size}"
when 'client'
  puts "client methods for #{emit_client} operations"
when 'all'
  ENUM_NAMES.each { |n| emit_enum(n) }
  STRING_ENUM_NAMES.each { |n| emit_string_enum(n) }
  INT_ENUM_NAMES.each { |n| emit_int_enum(n) }
  recs = SCHEMAS.keys.select { |n| record_name?(n) }
  recs.each { |n| emit_record(n) }
  UNIONS.each_key { |n| emit_union(n) }
  n = emit_client
  puts "enums: #{ENUM_NAMES.size}, records: #{recs.size}, unions: #{UNIONS.size}, client ops: #{n}"
else
  abort "unknown command: #{cmd} (enums|records|client|all)"
end
