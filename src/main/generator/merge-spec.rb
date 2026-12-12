#!/usr/bin/env ruby
# frozen_string_literal: true
#
# Copyright (c) 2026 The Latte Project
# SPDX-License-Identifier: MIT
#
# Three-way structural merge of the FusionAuth OpenAPI spec.
#
#   ruby src/main/generator/merge-spec.rb BASE OURS THEIRS OUT
#
#   BASE    pristine upstream spec at the version OURS was forked from
#   OURS    our corrected spec (src/main/openapi.yaml)
#   THEIRS  pristine upstream spec at the version we are moving to
#   OUT     where to write the merged spec
#
# The merge works on the parsed YAML tree, not on lines. The spec is thousands of near-identical blocks, so a line-based
# merge misaligns and produces conflicts that are not real. Each node is merged with the usual three-way rule: a side
# that did not change from BASE yields to the side that did. When both sides changed a node differently, OURS is kept
# and the node is listed as a conflict for a human to settle.
#
# Two things are not plain three-way merging. An operationId that upstream sets differently from ours resolves to
# upstream's, with ours recorded under x-deprecated-aliases on the operation. A description both sides changed resolves
# to upstream's wording.
#
# The report goes to stdout. Exit status is 0 when there are no conflicts and 1 when there are.
#
# Uses only the Ruby standard library and runs on the system Ruby (2.6).

require 'yaml'

ABSENT = Object.new.freeze

class Merger
  attr_reader :conflicts, :kept, :upstreamed, :removed_upstream, :renamed, :reworded

  def initialize
    @conflicts = []
    @renamed = []
    @reworded = []
    @kept = []
    @upstreamed = []
    @removed_upstream = []
  end

  def merge(base, ours, theirs, path)
    return theirs if same?(ours, theirs)

    # The operation id is the client method name. When upstream names an operation differently from us, whether it
    # renamed one of its own or adopted a route we had added first, upstream's name wins and ours is kept as a
    # deprecated alias so callers keep compiling.
    if path.last == 'operationId' && ours.is_a?(String) && theirs.is_a?(String) && !same?(theirs, base)
      @renamed << { path: path[0..-2], ours: ours, theirs: theirs }
      return theirs
    end

    return theirs if same?(ours, base)
    if same?(theirs, base)
      @kept << path
      return ours
    end

    if hash?(ours) && hash?(theirs) && (hash?(base) || base.equal?(ABSENT))
      return merge_hash(hash?(base) ? base : {}, ours, theirs, path)
    end

    if keyed?(ours) && keyed?(theirs) && (keyed?(base) || base.equal?(ABSENT))
      return merge_keyed(keyed?(base) ? base : [], ours, theirs, path)
    end

    if scalars?(ours) && scalars?(theirs) && scalars?(base)
      return theirs + (ours - base - theirs) - (base - ours)
    end

    # Descriptions are documentation, so upstream's wording wins. Listed in the report in case ours was a correction.
    if path.last == 'description' && theirs.is_a?(String)
      @reworded << { path: path, ours: ours, theirs: theirs } unless ours.to_s.strip.empty?
      return theirs
    end

    @conflicts << { path: path, base: base, ours: ours, theirs: theirs }
    ours
  end

  private

  def same?(a, b)
    return a.equal?(b) if a.equal?(ABSENT) || b.equal?(ABSENT)
    a == b
  end

  def hash?(v)
    v.is_a?(Hash)
  end

  # An array of parameter objects, which merge by (in, name) instead of by position.
  def keyed?(v)
    v.is_a?(Array) && (v.empty? || v.all? { |e| e.is_a?(Hash) && e.key?('name') && e.key?('in') })
  end

  def scalars?(v)
    v.is_a?(Array) && v.none? { |e| e.is_a?(Hash) || e.is_a?(Array) }
  end

  def merge_hash(base, ours, theirs, path)
    result = {}
    theirs.each_key do |key|
      value = merge_entry(base, ours, theirs, key, path)
      result[key] = value unless value.equal?(ABSENT)
    end

    # Keys that only OURS has keep their position relative to the keys around them in OURS.
    ours_keys = ours.keys
    ours_keys.each_with_index do |key, index|
      next if theirs.key?(key)
      value = merge_entry(base, ours, theirs, key, path)
      next if value.equal?(ABSENT)

      anchor = ours_keys[0...index].reverse.find { |k| result.key?(k) }
      result = insert_after(result, anchor, key, value)
    end
    result
  end

  def merge_entry(base, ours, theirs, key, path)
    b = base.key?(key) ? base[key] : ABSENT
    o = ours.key?(key) ? ours[key] : ABSENT
    t = theirs.key?(key) ? theirs[key] : ABSENT
    here = path + [key]

    if t.equal?(ABSENT)
      return ABSENT if o.equal?(ABSENT)
      if b.equal?(ABSENT)
        @kept << here
        return o
      end
      # Upstream removed it. Upstream wins, but say so when we had changed it.
      @removed_upstream << { path: here, modified: !same?(o, b) }
      return ABSENT
    end

    if o.equal?(ABSENT)
      return t if b.equal?(ABSENT)
      if same?(t, b)
        @kept << here
        return ABSENT
      end
      @conflicts << { path: here, base: b, ours: ABSENT, theirs: t }
      return ABSENT
    end

    @upstreamed << here if !same?(o, b) && same?(o, t)
    merge(b, o, t, here)
  end

  def insert_after(hash, anchor, key, value)
    return { key => value }.merge(hash) if anchor.nil?

    hash.each_with_object({}) do |(k, v), out|
      out[k] = v
      out[key] = value if k == anchor
    end
  end

  # Parameter order is the argument order of the generated client method, so OURS' order is kept and parameters that
  # only THEIRS has are slotted in after the parameter they follow upstream.
  def merge_keyed(base, ours, theirs, path)
    id = ->(e) { "#{e['in']}:#{e['name']}" }
    to_hash = ->(list) { list.each_with_object({}) { |e, h| h[id.call(e)] = e } }
    ours_by_id = to_hash.call(ours)
    theirs_by_id = to_hash.call(theirs)
    merged = merge_hash(to_hash.call(base), ours_by_id, theirs_by_id, path)

    order = ours_by_id.keys.select { |k| merged.key?(k) }
    theirs_keys = theirs_by_id.keys
    theirs_keys.each_with_index do |key, index|
      next if ours_by_id.key?(key) || !merged.key?(key)

      anchor = theirs_keys[0...index].reverse.find { |k| order.include?(k) }
      order.insert(anchor ? order.index(anchor) + 1 : 0, key)
    end
    order.map { |k| merged[k] }
  end
end

def show(value)
  return '(absent)' if value.equal?(ABSENT)
  text = value.is_a?(String) ? value : YAML.dump(value).sub(/\A---\s*/, '').strip
  text.length > 400 ? "#{text[0, 400]} ..." : text
end

def location(path)
  path.map { |p| p.to_s.include?('/') ? "[#{p}]" : p.to_s }.join(' > ')
end

# Collapse a list of changed node paths to the operations and schemas they belong to.
def owners(paths)
  paths.map do |p|
    if p[0] == 'paths'
      p.length >= 3 ? "#{p[2].upcase} #{p[1]}" : p[1].to_s
    elsif p[0] == 'components'
      p[1] == 'schemas' && p.length >= 3 ? "schema #{p[2]}" : p[0..2].join(' > ')
    else
      p[0].to_s
    end
  end.uniq
end

def operations(doc)
  doc['paths'].flat_map do |path, methods|
    methods.select { |verb, op| %w[get post put patch delete].include?(verb) && op.is_a?(Hash) }
           .map { |verb, op| [op['operationId'], verb.upcase, path, op] }
  end
end

def read(file)
  text = File.read(file, encoding: 'UTF-8')
  [text, YAML.load(text)]
end

abort "usage: #{$PROGRAM_NAME} BASE OURS THEIRS OUT" unless ARGV.length == 4

_, base = read(ARGV[0])
_, ours = read(ARGV[1])
theirs_text, theirs = read(ARGV[2])

merger = Merger.new
merged = {
  'components' => merger.merge(base['components'], ours['components'], theirs['components'], ['components']),
  'paths' => merger.merge(base['paths'], ours['paths'], theirs['paths'], ['paths'])
}

# Record each superseded operation id as a deprecated alias, right after the operationId key.
merger.renamed.each do |r|
  route, verb = r[:path][1], r[:path][2]
  op = merged['paths'][route][verb]
  aliases = (op['x-deprecated-aliases'] || []) | [r[:ours]]
  merged['paths'][route][verb] = op.reject { |k, _| k == 'x-deprecated-aliases' }.each_with_object({}) do |(k, v), out|
    out[k] = v
    out['x-deprecated-aliases'] = aliases if k == 'operationId'
  end
end

# Upstream writes the UUID format in uppercase on every tenant header. Lowercase is the registered token.
lowered = 0
walk = lambda do |node|
  case node
  when Hash
    if node['format'] == 'UUID'
      node['format'] = 'uuid'
      lowered += 1
    end
    node.each_value { |v| walk.call(v) }
  when Array
    node.each { |v| walk.call(v) }
  end
end
walk.call(merged)

# The header (openapi, info, servers, security) is taken verbatim from THEIRS so the version line moves with it. The
# body is a plain Psych dump, which reproduces upstream's formatting. Psych leaves the keys n and y bare; other YAML 1.1
# parsers read those as booleans, so they are quoted the way upstream quotes them.
header = theirs_text[/\A.*?(?=^components:)/m]
body = YAML.dump(merged).sub(/\A---\n/, '').gsub(/^(\s+)([ny]):$/, '\1"\2":')
File.write(ARGV[3], header + body)

base_ops = operations(base).map(&:first)
ours_ops = operations(ours).map(&:first)
theirs_ops = operations(theirs)
merged_ops = operations(merged)

puts "Merged #{base['info']['version']} (ours) with #{theirs['info']['version']} (upstream) into #{ARGV[3]}"
puts "Operations: #{merged_ops.length}. Schemas: #{merged['components']['schemas'].length}."
puts "Lowercased #{lowered} uppercase UUID formats."

new_ops = theirs_ops.reject { |id, *| base_ops.include?(id) }
puts "\n## New upstream operations (#{new_ops.length})"
new_ops.each { |id, verb, path, _| puts "- #{id}: #{verb} #{path}" }

renamed_from = merger.renamed.map { |r| r[:ours] }
gone = base_ops - theirs_ops.map(&:first) - renamed_from
puts "\n## Operations upstream removed (#{gone.length})"
puts 'The route and verb are gone from the spec. The client method goes with it.' unless gone.empty?
gone.each { |id| puts "- #{id}#{ours_ops.include?(id) ? '' : ' (we had already dropped it)'}" }

new_schemas = theirs['components']['schemas'].keys - base['components']['schemas'].keys
puts "\n## New upstream schemas (#{new_schemas.length})"
puts new_schemas.join(', ') unless new_schemas.empty?

# Two operations on one path and verb cannot both exist, but one id can be listed twice if upstream adopted a route
# we had added under a different id.
names = merged_ops.flat_map { |id, verb, path, op| ([id] + (op['x-deprecated-aliases'] || [])).map { |n| [n, verb, path] } }
dupes = names.group_by(&:first).select { |_, v| v.length > 1 }
puts "\n## Duplicate operation ids and aliases (#{dupes.length})"
dupes.each { |id, list| puts "- #{id}: #{list.map { |_, verb, path| "#{verb} #{path}" }.join(', ')}" }

puts "\n## Renamed operations (#{merger.renamed.length})"
puts 'Upstream\'s id is now the method name. The old id is kept in x-deprecated-aliases and generated as a @Deprecated method.'
merger.renamed.each { |r| puts "- #{r[:ours]} -> #{r[:theirs]} (#{r[:path][2].upcase} #{r[:path][1]})" }

# Upstream types nearly every path and query parameter as a bare string. Ours carry format: uuid on entity ids and real
# types on booleans, numbers and lists, so parameters on operations new to us need the same review.
bare = []
merged_ops.each do |id, _, _, op|
  next if base_ops.include?(id) || ours_ops.include?(id) || renamed_from.include?((op['x-deprecated-aliases'] || []).first)
  names = (op['parameters'] || []).select do |param|
    schema = param['schema'] || {}
    %w[path query].include?(param['in']) && schema['type'] == 'string' && !schema.key?('format')
  end
  bare << "#{id}: #{names.map { |param| "#{param['name']} (#{param['in']})" }.join(', ')}" unless names.empty?
end
puts "\n## New operations with bare string parameters (#{bare.length})"
puts 'Review each against the API docs and the live server. Entity ids take format: uuid unless the id is opaque;'
puts 'flags are boolean, counts and offsets are integer, repeated parameters are arrays.'
bare.each { |line| puts "- #{line}" }

puts "\n## Our fixes that upstream now ships (#{owners(merger.upstreamed).length})"
owners(merger.upstreamed).each { |o| puts "- #{o}" }

puts "\n## Upstream removals (#{merger.removed_upstream.length})"
merger.removed_upstream.each do |r|
  puts "- #{location(r[:path])}#{r[:modified] ? ' (we had changed it; our change is dropped)' : ''}"
end

kept = owners(merger.kept)
puts "\n## Our fixes carried forward: #{merger.kept.length} nodes in #{kept.length} operations and schemas"

puts "\n## Descriptions where upstream's wording replaced ours (#{merger.reworded.length})"
merger.reworded.each do |r|
  puts "- #{location(r[:path][0..-2])}"
  puts "  ours:   #{show(r[:ours])}"
  puts "  theirs: #{show(r[:theirs])}"
end

puts "\n## Conflicts (#{merger.conflicts.length})"
puts 'Both sides changed these. OURS was written to the output; settle each one by hand.' unless merger.conflicts.empty?
merger.conflicts.each_with_index do |c, i|
  puts "\n### #{i + 1}. #{location(c[:path])}"
  puts "base:   #{show(c[:base])}"
  puts "ours:   #{show(c[:ours])}"
  puts "theirs: #{show(c[:theirs])}"
end

exit(merger.conflicts.empty? ? 0 : 1)
