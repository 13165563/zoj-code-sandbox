@echo off
REM 开发环境启动脚本 (Windows)

set JAVA_OPTS=-server ^
-Xms512m ^
-Xmx1024m ^
-XX:+UseG1GC ^
-XX:MaxGCPauseMillis=200 ^
-Dfile.encoding=UTF-8 ^
-Djava.security.egd=file:/dev/./urandom ^
-Djava.net.preferIPv4Stack=true ^
-Djava.net.preferIPv6Addresses=false ^
-Dcom.sun.management.jmxremote ^
-Dspring.jmx.enabled=true ^
-Dspring.liveBeansView.mbeanDomain ^
-Dspring.application.admin.enabled=true ^
-Dmanagement.endpoints.jmx.exposure.include=*

echo Starting application with development profile...
echo JAVA_OPTS: %JAVA_OPTS%

java %JAVA_OPTS% -jar target/zoj-code-sandbox-0.0.1-SNAPSHOT.jar