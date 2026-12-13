#!/usr/bin/env bash
#
# Copyright (c) 2026 The Latte Project
# SPDX-License-Identifier: MIT
#
# Compiles and runs one functional test class against a FusionAuth that is already up, without touching build/ or
# restarting the server. Use it while writing a test:
#
#   FUSIONAUTH_FUNCTIONAL_KEEP=1 latte functional     # once, to build the client and leave the server running
#   src/test/fusionauth/run-one.sh GroupTest          # as often as needed
#
# Only the harness and the named class are compiled, so a half-written test elsewhere does not get in the way.
set -euo pipefail

class="${1:?Usage: run-one.sh <TestClass>}"
root="$(cd "$(dirname "$0")/../../.." && pwd)"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT

repository="$HOME/.m2/repository"
modules="$repository/org/testng/testng/7.12.0/testng-7.12.0.jar"
modules="$modules:$repository/org/slf4j/slf4j-api/2.0.16/slf4j-api-2.0.16.jar"
modules="$modules:$repository/org/jcommander/jcommander/1.83/jcommander-1.83.jar"
modules="$modules:$repository/org/webjars/jquery/3.7.1/jquery-3.7.1.jar"
modules="$modules:$(ls "$root"/build/jars/fusionauth-[0-9]*.jar | grep -v -- '-src' | head -1)"

tests="$root/src/test/java/org/lattejava/fusionauth"
javac -g -proc:none --module-path "$modules" -d "$out/classes" \
  "$root/src/test/java/module-info.java" \
  "$tests"/tests/*.java "$tests"/domain/tests/*.java \
  "$tests"/functional/tests/{BaseFunctionalTest,Fixtures,RecordAsserter,ErrorAsserter}.java \
  "$tests/functional/tests/$class.java"

java --module-path "$modules:$out/classes" --add-modules ALL-MODULE-PATH,org.lattejava.fusionauth.tests \
  --module org.testng/org.testng.TestNG -d "$out/reports" -verbose 2 \
  -testclass "org.lattejava.fusionauth.functional.tests.$class"
