@echo off
REM 生产环境启动脚本 (Windows)
REM 移除了JMX相关参数，提高安全性

set JAVA_OPTS=-server ^
-Xms512m ^
-Xmx1024m ^
-XX:+UseG1GC ^
-XX:MaxGCPauseMillis=200 ^
-Dfile.encoding=UTF-8 ^
-Djava.security.egd=file:/dev/./urandom ^
-Djava.net.preferIPv4Stack=true ^
-Djava.net.preferIPv6Addresses=false

echo Starting application with production profile...
echo JAVA_OPTS: %JAVA_OPTS%

java %JAVA_OPTS% -jar target/zoj-code-sandbox-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod