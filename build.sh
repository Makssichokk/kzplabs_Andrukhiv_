#!/bin/sh
# Збирання й перевірка (JDK 21): ./build.sh
set -e
rm -rf out/classes out/test
mkdir -p out/classes out/test
javac -encoding UTF-8 -d out/classes $(find src/main/java -name '*.java')
javac -encoding UTF-8 -cp out/classes -d out/test $(find src/test/java -name '*.java')
java -cp out/classes ua.lpnu.kzp.catalog.app.Main --queries
java -cp out/classes:out/test ua.lpnu.kzp.catalog.Lab05Check
