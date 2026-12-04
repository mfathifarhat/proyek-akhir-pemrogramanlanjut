@echo off
rem Compile lalu jalankan aplikasi GUI. Butuh JDK 11+ dan SWI-Prolog (swipl) di PATH.
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt || exit /b 1
java -cp out sigma_pc.Main
