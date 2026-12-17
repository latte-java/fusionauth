#!/usr/bin/env ruby
# frozen_string_literal: true
#
# Copyright (c) 2026 The Latte Project
# SPDX-License-Identifier: MIT
#
# Checks every response the functional tests received against src/main/openapi.yaml. ResponseRecorder writes the
# responses to build/functional-responses.tsv during the run. This finds what a test misses when it does not assert on
# a member:
#
#   - a value whose JSON type the spec gets wrong, which the client fails to parse or drops
#   - a key the spec does not declare, which the client drops without a word
#   - an enum value the spec does not list
#   - a body on an operation that declares none
#
# Exits 1 when it finds any of these, and writes the full report to build/functional-responses.txt.
#
#   ruby src/test/fusionauth/responses.rb

require 'json'
require 'set'
require 'yaml'

root = File.expand_path('../../..', __dir__)
input = File.join(root, 'build/functional-responses.tsv')
abort "No responses were recorded at [#{input}]. Run [latte functional] first." unless File.exist?(input)

spec = YAML.load_file(File.join(root, 'src/main/openapi.yaml'))
SCHEMAS = spec['components']['schemas']

# Each operation as [method, path regex, number of path parameters, operation]. A literal segment beats a parameter,
# so /api/user/search matches its own operation and not /api/user/{userId}.
OPERATIONS = spec['paths'].flat_map do |path, item|
  pattern = Regexp.new("\\A#{path.split(/(\{[^}]+\})/).map { |s| s.start_with?('{') ? '[^/]+' : Regexp.escape(s) }.join}\\z")
  item.map do |method, op|
    [method.upcase, pattern, path.count('{'), op] if op.is_a?(Hash) && op['responses']
  end.compact
end

def operation(method, path)
  OPERATIONS.select { |m, pattern, _, _| m == method && pattern.match?(path) }.min_by { |_, _, params, _| params }&.last
end

def shape(value)
  case value
  when Hash then 'object'
  when Array then 'array'
  when String then 'string'
  when true, false then 'boolean'
  when Integer then 'integer'
  when Numeric then 'number'
  end
end

class Checker
  attr_reader :findings

  def initialize
    @findings = Hash.new { |h, k| h[k] = Set.new }
  end

  def report(message, route)
    @findings[message] << route
  end

  def expect_shape(expected, value, where, route)
    actual = shape(value)
    ok = actual == expected || (expected == 'number' && actual == 'integer')
    report("#{where}: the spec says #{expected}, the server sent #{actual}", route) unless ok
    ok
  end

  # A property or items node
  def node(node, value, where, route)
    return if value.nil? || node.nil?
    return schema(node['$ref'].split('/').last, value, where, route) if node['$ref']
    return if node['oneOf']

    case node['type']
    when 'array'
      return unless expect_shape('array', value, where, route)

      value.each { |element| node(node['items'] || {}, element, "#{where}[]", route) }
    when 'object'
      # The generator types an inline object as a map
      return unless expect_shape('object', value, where, route)

      extra = node['additionalProperties']
      value.each_value { |v| node(extra, v, "#{where}{}", route) } if extra.is_a?(Hash) && !extra.empty?
    when 'string', 'boolean', 'integer', 'number'
      expect_shape(node['type'], value, where, route)
      report("#{where}: [#{value}] is not one of the spec's values", route) if node['enum'] && !node['enum'].include?(value)
    end
  end

  def properties(schema, value, where, route, discriminator = nil)
    declared = schema['properties'] || {}
    catch_all = declared.values.any? { |p| p.is_a?(Hash) && p['x-catch-all'] }
    value.each do |key, v|
      if declared.key?(key)
        node(declared[key], v, "#{where}.#{key}", route)
      elsif !catch_all && key != discriminator
        report("#{where}.#{key}: the server sent it, the spec does not declare it", route)
      end
    end
  end

  def schema(name, value, where, route)
    return expect_shape('integer', value, where, route) if name == 'ZonedDateTime'
    return expect_shape('string', value, where, route) if %w[LocalDate Locale ZoneId].include?(name)

    schema = SCHEMAS[name] or return report("#{where}: the spec has no schema [#{name}]", route)
    if schema['oneOf'] && schema['discriminator']
      return unless expect_shape('object', value, where, route)

      property = schema['discriminator']['propertyName']
      ref = schema['discriminator']['mapping'][value[property]]
      return report("#{where}.#{property}: [#{value[property]}] is not one of the spec's values", route) unless ref

      subtype = ref.split('/').last
      return properties(SCHEMAS[subtype], value, subtype, route, property)
    end
    return node(schema, value, name, route) unless schema['type'] == 'object'
    # A named object with no properties and a typed additionalProperties is a map; any other is a record, which drops
    # every key it does not declare
    return node(schema, value, name, route) if (schema['properties'] || {}).empty? && schema['additionalProperties'].is_a?(Hash)
    return unless expect_shape('object', value, where, route)

    properties(schema, value, name, route)
  end
end

checker = Checker.new
count = 0
File.foreach(input, encoding: 'UTF-8') do |line|
  method, path, status, body = line.chomp.split("\t", 4)
  route = "#{method} #{path}"
  count += 1
  op = operation(method, path)
  next checker.report("#{route}: no operation in the spec", route) unless op

  response = op['responses'][status] || op['responses']['200'] || op['responses']['default']
  schema = response&.dig('content', 'application/json', 'schema')
  next checker.report("#{op['operationId']}: answered [#{status}] with a body, the spec declares none", route) unless schema

  checker.node(schema, JSON.parse(body), op['operationId'], route)
end

report = +"Responses checked against the spec: #{count}\n"
if checker.findings.empty?
  report << "Every response matches the spec.\n"
else
  report << "Responses that do not match the spec (#{checker.findings.size}):\n"
  checker.findings.sort.each { |message, routes| report << "  #{message}   e.g. #{routes.min}\n" }
end
File.write(File.join(root, 'build/functional-responses.txt'), report)
puts report
exit(checker.findings.empty? ? 0 : 1)
