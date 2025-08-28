# 代码沙箱API使用说明

## 概述

代码沙箱提供RESTful API接口，用于安全执行用户提交的代码。支持多种编程语言和执行环境。

## API接口

### 1. 执行代码

#### 请求URL
```
POST /api/execute
```

#### 请求头
对于签名验证方式，需要提供以下请求头：

| 头部名称 | 必填 | 说明 |
|---------|------|------|
| Access-Key | 是 | 访问密钥 |
| Sign | 是 | 签名 |
| Timestamp | 是 | 时间戳（秒） |

对于简单密钥验证方式，需要提供以下请求头：

| 头部名称 | 必填 | 说明 |
|---------|------|------|
| Authorization | 是 | 授权密钥 |

#### 请求参数

| 参数名称 | 类型 | 必填 | 说明 |
|---------|------|------|------|
| code | string | 是 | 待执行的代码 |
| inputList | array | 是 | 输入用例列表 |
| language | string | 是 | 编程语言 |
| type | string | 否 | 沙箱类型（native/docker），默认为native |

#### 请求示例

```json
{
  "code": "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, World!\");\n    }\n}",
  "inputList": [""],
  "language": "java",
  "type": "docker"
}
```

#### 响应参数

| 参数名称 | 类型 | 说明 |
|---------|------|------|
| outputList | array | 输出结果列表 |
| message | string | 执行信息 |
| status | integer | 执行状态（1-成功，其他-失败） |
| judgeInfo | object | 判题信息 |

#### 响应示例

```json
{
  "outputList": ["Hello, World!"],
  "message": "执行成功",
  "status": 1,
  "judgeInfo": {
    "memory": 0,
    "time": 0,
    "message": null
  }
}
```

### 2. 健康检查

#### 请求URL
```
GET /api/health
```

#### 响应示例
```
OK
```

## 鉴权方式

### 1. 签名验证（推荐）

签名验证通过以下步骤实现：

1. 准备参数：
   - Access-Key：访问密钥
   - Secret-Key：密钥（仅用于签名计算，不传输）
   - Timestamp：当前时间戳（秒）
   - 请求体：完整的请求JSON字符串

2. 计算签名：
   ```
   Sign = MD5(Access-Key + 请求体 + Timestamp)
   ```

3. 添加请求头：
   ```
   Access-Key: {access_key}
   Timestamp: {timestamp}
   Sign: {sign}
   ```

### 2. 简单密钥验证

在请求头中添加：
```
Authorization: zoj
```

### 3. 无验证（仅测试）

部分接口不进行鉴权验证，仅用于测试。

## 错误处理

API使用HTTP状态码表示请求结果：

| 状态码 | 说明 |
|-------|------|
| 200 | 请求成功 |
| 400 | 请求参数错误 |
| 401 | 鉴权失败 |
| 403 | 禁止访问 |
| 500 | 服务器内部错误 |

## 安全说明

### 1. 防重放攻击

通过Timestamp参数防止重放攻击，时间戳与服务器时间差不能超过5分钟。

### 2. 密钥管理

- Access-Key用于标识调用方
- Secret-Key用于签名计算，必须安全存储
- 建议定期更换密钥

### 3. 传输安全

建议通过HTTPS协议调用API，确保数据传输安全。

## 示例代码

### Java调用示例

```java
// 创建执行请求
ExecuteCodeRequest request = new ExecuteCodeRequest();
request.setCode("public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, World!\");\n    }\n}");
request.setInputList(Arrays.asList(""));
request.setLanguage("java");
request.setType("docker");

// 使用签名验证方式调用API
String url = "http://localhost:8080/api/execute";
String accessKey = "accessKey123";
String secretKey = "secretKey456";
String result = ApiClientUtil.executeCodeWithSignature(url, request, accessKey, secretKey);
System.out.println(result);

// 使用简单密钥验证方式调用API
String result2 = ApiClientUtil.executeCodeWithSimpleAuth(url, request);
System.out.println(result2);
```

### Python调用示例

```python
import requests
import json
import time
import hashlib

# 请求参数
url = "http://localhost:8080/api/execute"
access_key = "accessKey123"
secret_key = "secretKey456"

data = {
    "code": "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, World!\");\n    }\n}",
    "inputList": [""],
    "language": "java",
    "type": "docker"
}

# 签名验证方式
request_body = json.dumps(data, separators=(',', ':'))
timestamp = str(int(time.time()))
sign_str = access_key + request_body + timestamp
sign = hashlib.md5(sign_str.encode('utf-8')).hexdigest()

headers = {
    "Access-Key": access_key,
    "Sign": sign,
    "Timestamp": timestamp
}

response = requests.post(url, json=data, headers=headers)
print(response.text)
```

## 部署建议

### 1. 环境要求

- Java 17+
- Docker（如需使用Docker沙箱）
- 内存：建议至少2GB
- 磁盘：建议至少10GB可用空间

### 2. 安全配置

1. 配置受信任的Access-Key和Secret-Key列表
2. 限制API调用频率
3. 配置防火墙规则，仅允许受信任的IP访问
4. 定期更新依赖库和基础镜像

### 3. 性能优化

1. 根据实际需求调整资源限制（内存、CPU）
2. 配置适当的超时时间
3. 启用seccomp等安全配置
4. 监控系统资源使用情况

## API客户端工具类使用说明

项目提供了ApiClientUtil工具类，简化API调用过程：

### 签名验证方式调用

```java
// 构造请求参数
ExecuteCodeRequest request = new ExecuteCodeRequest();
request.setCode("public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, World!\");\n    }\n}");
request.setInputList(Arrays.asList(""));
request.setLanguage("java");

// 使用签名验证方式调用API
String url = "http://localhost:8080/api/execute";
String accessKey = "your_access_key";
String secretKey = "your_secret_key";
String result = ApiClientUtil.executeCodeWithSignature(url, request, accessKey, secretKey);
```

### 简单密钥验证方式调用

```java
// 使用简单密钥验证方式调用API
String result = ApiClientUtil.executeCodeWithSimpleAuth(url, request);
```

### 仅获取请求头

如果需要手动构造请求，可以使用以下方法获取请求头：

```java
// 获取签名验证请求头
Map<String, String> signatureHeaders = ApiClientUtil.getSignatureHeaders(
    JSONUtil.toJsonStr(request), accessKey, secretKey);

// 获取简单密钥验证请求头
Map<String, String> simpleAuthHeaders = ApiClientUtil.getSimpleAuthHeaders();
```