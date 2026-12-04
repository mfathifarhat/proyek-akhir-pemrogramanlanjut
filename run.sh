#!/bin/sh
# Compile lalu jalankan aplikasi GUI. Butuh JDK 11+ dan SWI-Prolog (swipl) di PATH.
mkdir -p out
javac -d out $(find src -name "*.java") || exit 1
java -cp out sigma_pc.Main
