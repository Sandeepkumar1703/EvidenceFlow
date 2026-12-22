@echo off
rem Run from a dedicated cmd.exe session. No permanent environment changes.
for %%I in ("%~dp0..\.evidenceflow\tools") do set "EF_TOOLS=%%~fI"
if not exist "%EF_TOOLS%\jdk-21.0.13.1+2\bin\javac.exe" exit /b 3
if not exist "%EF_TOOLS%\apache-maven-3.10.3\bin\mvn.cmd" exit /b 3
set "JAVA_HOME=%EF_TOOLS%\jdk-21.0.13.1+2"
set "EF_MAVEN_HOME=%EF_TOOLS%\apache-maven-3.10.3"
set "MAVEN_USER_HOME=%EF_TOOLS%\cache"
set "MAVEN_OPTS=-Xmx512m "-Dmaven.repo.local=%MAVEN_USER_HOME%\repository""
set "PATH=%JAVA_HOME%\bin;%EF_MAVEN_HOME%\bin;%~dp0;%PATH%"
