package com.apartment.consultation.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 智谱 GLM 对话客户端：知识库未命中时调用大模型生成答复。
 * 采用同步调用，超时或异常一律返回 null，由业务层回退到兜底话术，
 * 避免外部服务不可用导致咨询接口整体失败。
 */
@Component
public class GlmChatClient {

    private static final Logger log = LoggerFactory.getLogger(GlmChatClient.class);

    private final boolean enabled;
    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final Duration timeout;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public GlmChatClient(@Value("${app.ai.enabled:false}") boolean enabled,
                         @Value("${app.ai.api-key:}") String apiKey,
                         @Value("${app.ai.base-url:https://open.bigmodel.cn/api/paas/v4/chat/completions}") String baseUrl,
                         @Value("${app.ai.model:glm-4-flash}") String model,
                         @Value("${app.ai.timeout-seconds:25}") int timeoutSeconds,
                         ObjectMapper objectMapper) {
        this.enabled = enabled;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /** 是否具备调用条件：开关打开且已配置密钥 */
    public boolean isAvailable() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }

    public String getModel() {
        return model;
    }

    /**
     * 调用对话接口。
     *
     * @param systemPrompt 系统提示词，用于约束角色与答复边界
     * @param history      历史消息（role 为 user / assistant），可为空
     * @param question     本次提问
     * @return 答复文本；调用失败或返回为空时返回 null
     */
    public String chat(String systemPrompt, List<Map<String, String>> history, String question) {
        if (!isAvailable()) {
            return null;
        }
        try {
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(message("system", systemPrompt));
            if (history != null) {
                messages.addAll(history);
            }
            messages.add(message("user", question));

            Map<String, Object> body = new HashMap<>();
            body.put("model", model);
            body.put("messages", messages);
            body.put("temperature", 0.6);
            body.put("max_tokens", 800);

            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(
                            objectMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                log.warn("GLM 调用返回非 200：status={}，body={}", response.statusCode(), abbreviate(response.body()));
                return null;
            }
            JsonNode root = objectMapper.readTree(response.body());
            String answer = root.path("choices").path(0).path("message").path("content").asText("").trim();
            if (answer.isEmpty()) {
                log.warn("GLM 返回内容为空：{}", abbreviate(response.body()));
                return null;
            }
            return answer;
        } catch (Exception e) {
            // 超时、网络异常、返回结构异常都在这里兜住，不影响业务主流程
            log.warn("GLM 调用异常：{}", e.getMessage());
            return null;
        }
    }

    private Map<String, String> message(String role, String content) {
        Map<String, String> item = new HashMap<>();
        item.put("role", role);
        item.put("content", content);
        return item;
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() > 300 ? text.substring(0, 300) + "..." : text;
    }
}
