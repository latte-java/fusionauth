#!/usr/bin/env ruby
# frozen_string_literal: true
#
# Copyright (c) 2026 The Latte Project
# SPDX-License-Identifier: MIT
#
# Reports which FusionAuthClient methods the functional tests call. It reads source, not a run: a method counts as
# covered when a test under src/test/java calls it on `client`. Deprecated aliases are reported separately because each
# one only delegates.
#
#   ruby src/test/fusionauth/coverage.rb            # summary, plus the full list in build/functional-coverage.txt
#   ruby src/test/fusionauth/coverage.rb --list     # also print every uncovered method

root = File.expand_path('../../..', __dir__)
client = File.read(File.join(root, 'src/main/java/org/lattejava/fusionauth/FusionAuthClient.java'), encoding: 'UTF-8')

methods = []
deprecated = []
previous = ''
client.each_line do |line|
  if (match = line.match(/^  public [A-Za-z<>, ]+ ([A-Za-z0-9_]+)\(/))
    (previous.include?('@Deprecated') ? deprecated : methods) << match[1]
  end
  previous = line unless line.strip.empty?
end
methods.uniq!
deprecated.uniq!

called = Dir.glob(File.join(root, 'src/test/java/**/*.java')).flat_map do |file|
  File.read(file, encoding: 'UTF-8').scan(/\bclient\s*\.\s*([A-Za-z0-9_]+)\(/).flatten
end.uniq

covered = methods & called
missing = methods - called
percent = methods.empty? ? 0 : (covered.length * 100.0 / methods.length).round

report = +"Client methods called by a test: #{covered.length} of #{methods.length} (#{percent}%)\n"
report << "Deprecated aliases called by a test: #{(deprecated & called).length} of #{deprecated.length}\n"
report << "\nNot called by any test (#{missing.length}):\n"
missing.sort.each { |name| report << "  #{name}\n" }

out = File.join(root, 'build/functional-coverage.txt')
if Dir.exist?(File.dirname(out))
  File.write(out, report)
end

puts ARGV.include?('--list') ? report : report.lines.first(2).join
puts "Full list: build/functional-coverage.txt" unless ARGV.include?('--list')
