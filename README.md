# ZOJ Code Sandbox

在线代码沙箱系统，用于安全地执行用户提交的代码。

## 项目介绍

该项目是一个代码沙箱服务，用于安全地执行用户提交的代码，可能用于在线判题系统（如 OJ 系统）。

## 技术架构

- Spring Boot 3.5.4
- Java 17
- Maven 3.x
- Docker (用于代码执行环境隔离)
- 多种编程语言支持（Java、Python、C++等）
- API访问鉴权机制（简单密钥验证和签名验证）
- 安全隔离执行环境（原生和Docker两种实现方式）
- 资源限制机制（时间、内存等）

## 开发环境运行

```bash
# 方式1：使用Maven运行
mvn spring-boot:run

# 方式2：使用开发环境启动脚本（推荐）
./run-dev.sh

# Windows环境下使用
run-dev.bat

# 方式3：打包后运行
mvn clean package
java -jar target/zoj-code-sandbox-0.0.1-SNAPSHOT.jar
```

## 配置说明

### application.yml

```yaml
api:
  security:
    trusted-keys:
      - trusted_key_1
      - trusted_key_2
      - trusted_key_3
      - accessKey123
    secret-keys:
      accessKey123: secretKey123
      trusted_key_1: trusted_secret_1
      trusted_key_2: trusted_secret_2
      trusted_key_3: trusted_secret_3
    authorization-key: zoj_code_sandbox_auth_key
    signature-time-window: 600000  # 10分钟 (10 * 60 * 1000 ms)
```

### 配置项说明

- `api.security.trusted-keys`: 受信任的访问密钥列表
- `api.security.secret-keys`: 密钥映射表，用于签名验证
- `api.security.authorization-key`: 简单鉴权方式使用的授权密钥
- `api.security.signature-time-window`: 签名验证的时间窗口（毫秒）

## 生产环境部署

为了安全性和性能考虑，生产环境应该禁用开发工具和JMX监控功能。

### 使用生产环境配置文件运行

```bash
# Unix/Linux/macOS
./run-prod.sh

# Windows
run-prod.bat

# 生产环境启动并指定配置
java -Djava.net.preferIPv4Stack=true -Djava.net.preferIPv6Addresses=false \
-Dlog.path=logs -jar target/zoj-code-sandbox-0.0.1-SNAPSHOT.jar \
--spring.profiles.active=prod
```

## 使用方式

### 启动项目

```bash
# 开发环境启动
./run-dev.sh

# 生产环境启动
./run-prod.sh
```

### API接口

#### 1. 执行代码接口

- URL: `/executeCode`
- Method: POST
- Headers:
  - `Access-Key`: 访问密钥
  - `Sign`: 签名
  - `Timestamp`: 时间戳
  - `Sandbox-Type`: 沙箱类型（可选，`native`或`docker`，默认为`docker`）
- RequestBody:
  ```json
  {
    "code": "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello World\");\n    }\n}",
    "language": "java",
    "inputList": ["1 2", "3 4"]
  }
  ```

#### 2. 健康检查接口

- URL: `/health`
- Method: GET

或者手动指定生产环境配置：

```bash
java -Djava.net.preferIPv4Stack=true -Djava.net.preferIPv6Addresses=false -jar target/zoj-code-sandbox-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

### 生产环境特性

1. 禁用Spring Boot DevTools，提高性能和安全性
2. 禁用JMX监控功能，减少安全风险
3. 禁用LiveReload功能
4. 更严格的资源限制和安全配置

## 网络配置

应用默认会绑定到IPv4地址。如果遇到IPv6绑定问题，请确保：
1. 启动时添加JVM参数: `-Djava.net.preferIPv4Stack=true -Djava.net.preferIPv6Addresses=false`
2. 配置文件中设置: `server.address: 0.0.0.0`

验证网络绑定状态：
```bash
ss -tuln | grep 8080
# 应该显示类似以下内容:
# tcp    LISTEN     0      100    0.0.0.0:8080               0.0.0.0:*
```

## 安全机制

1. **API访问鉴权**: 支持简单密钥验证和签名验证两种方式
2. **代码执行隔离**: 
   - 原生沙箱通过Java安全管理器限制代码权限
   - Docker沙箱通过容器化技术实现进程隔离
3. **资源限制**: 
   - 时间限制：防止代码执行超时
   - 内存限制：防止内存溢出攻击
4. **防重放攻击**: 签名验证机制中包含时间戳验证

## Docker沙箱使用指南

### 准备工作

1. 确保服务器已安装Docker并正常运行
2. 拉取或构建代码执行的基础镜像
   ```bash
   docker pull openjdk:8-jdk-alpine  # Java基础镜像
   docker pull python:3.9-slim        # Python基础镜像
   docker pull gcc:latest             # C/C++基础镜像
   ```

### 配置Docker沙箱

在application.yml中配置Docker相关参数：
```yaml
docker:
  enabled: true
  image:
    java: openjdk:8-jdk-alpine
    python: python:3.9-slim
    cpp: gcc:latest
  memory-limit: 256m
  cpu-shares: 512
  timeout: 5000  # 5秒超时时间
```

### Docker沙箱优势

- 提供更强的隔离性
- 支持多种编程语言
- 可以精确控制资源使用
- 更好的防止恶意代码

### 注意事项

1. Docker沙箱需要服务器支持Docker环境
2. 确保Docker有足够的基础镜像
3. 根据服务器资源合理配置内存和CPU限制
4. 设置合理的超时时间防止长时间运行