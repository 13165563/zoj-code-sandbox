package com.zluolan.zojcodesandbox.utils;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.zluolan.zojcodesandbox.model.ExecuteCodeRequest;

import java.util.HashMap;
import java.util.Map;

/**
 * API客户端工具类
 * 提供代码沙箱API调用的便捷方法
 * 支持多种认证方式，包含签名验证和简单密钥验证
 */
public class ApiClientUtil {

    /**
     * 使用签名验证方式执行代码
     *
     * @param baseUrl    API基础URL
     * @param request    执行代码请求
     * @param accessKey  访问密钥
     * @param secretKey  密钥
     * @return API响应结果
     */
    public static String executeCodeWithSignature(String baseUrl, ExecuteCodeRequest request, String accessKey, String secretKey) {
        String url = baseUrl + "/api/execute";
        String requestBody = JSONUtil.toJsonStr(request);
        Map<String, String> headers = getSignatureHeaders(requestBody, accessKey, secretKey);

        HttpResponse response = HttpRequest.post(url)
                .addHeaders(headers)
                .body(requestBody)
                .execute();

        return response.body();
    }

    /**
     * 使用简单密钥验证方式执行代码
     *
     * @param baseUrl API基础URL
     * @param request 执行代码请求
     * @return API响应结果
     */
    public static String executeCodeWithSimpleAuth(String baseUrl, ExecuteCodeRequest request) {
        String url = baseUrl + "/api/execute";
        String requestBody = JSONUtil.toJsonStr(request);
        Map<String, String> headers = getSimpleAuthHeaders();

        HttpResponse response = HttpRequest.post(url)
                .addHeaders(headers)
                .body(requestBody)
                .execute();

        return response.body();
    }

    /**
     * 构造签名验证所需的请求头
     *
     * 签名算法：Sign = MD5(Access-Key + RequestBody + Timestamp)
     *
     * @param requestBody 请求体JSON字符串
     * @param accessKey   访问密钥
     * @param secretKey   密钥（用于签名计算，不直接传输）
     * @return 包含签名验证所需请求头的Map
     */
    public static Map<String, String> getSignatureHeaders(String requestBody, String accessKey, String secretKey) {
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String signContent = accessKey + requestBody + timestamp;
        String sign = DigestUtil.md5Hex(signContent);

        Map<String, String> headers = new HashMap<>();
        headers.put("Access-Key", accessKey);
        headers.put("Sign", sign);
        headers.put("Timestamp", timestamp);
        return headers;
    }

    /**
     * 构造简单密钥验证所需的请求头
     *
     * @return 包含简单密钥验证所需请求头的Map
     */
    public static Map<String, String> getSimpleAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "zoj");
        return headers;
    }

    /**
     * 生成随机的AccessKey和SecretKey（仅用于测试）
     *
     * @return 包含AccessKey和SecretKey的Map
     */
    public static Map<String, String> generateTestKeys() {
        Map<String, String> keys = new HashMap<>();
        keys.put("accessKey", RandomUtil.randomString(16));
        keys.put("secretKey", RandomUtil.randomString(32));
        return keys;
    }

    /**
     * 健康检查API调用示例
     *
     * @param baseUrl API基础URL
     * @return 健康状态
     */
    public static String healthCheck(String baseUrl) {
        String url = baseUrl + "/api/health";
        HttpResponse response = HttpRequest.get(url).execute();
        return response.body();
    }
}