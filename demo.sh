#!/bin/sh
# Menjalankan skenario LKM tanpa GUI (uji cepat Java + Prolog).
mkdir -p out
javac -d out $(find src -name "*.java") || exit 1
java -cp out sigma_pc.DemoScenario
