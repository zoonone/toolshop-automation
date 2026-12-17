package io.github.zoonone.toolshop.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.MissingNode;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;

import java.util.Map;

/**
 * Playwright의 APIRequestContext를 감싼 얇은 HTTP 클라이언트.
 * UI와 같은 도구로 API를 다뤄 의존성을 늘리지 않았다.
 */
public class ApiClient implements AutoCloseable {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final APIRequestContext request;

    public ApiClient(Playwright playwright, String baseUrl) {
        this.request = playwright.request().newContext(new APIRequest.NewContextOptions()
                .setBaseURL(baseUrl)
                .setExtraHTTPHeaders(Map.of("Accept", "application/json")));
    }

    public ApiResult get(String path) {
        return send("GET", path, null, null);
    }

    public ApiResult get(String path, String token) {
        return send("GET", path, null, token);
    }

    public ApiResult post(String path, Object body) {
        return send("POST", path, body, null);
    }

    public ApiResult post(String path, Object body, String token) {
        return send("POST", path, body, token);
    }

    public ApiResult put(String path, Object body) {
        return send("PUT", path, body, null);
    }

    public ApiResult delete(String path) {
        return send("DELETE", path, null, null);
    }

    private ApiResult send(String method, String path, Object body, String token) {
        RequestOptions options = RequestOptions.create().setMethod(method);
        if (token != null) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        if (body != null) {
            options.setHeader("Content-Type", "application/json");
            options.setData(toJson(body));
        }
        APIResponse response = request.fetch(path, options);
        String text = response.text();
        return new ApiResult(method + " " + path, response.status(), text, parse(text));
    }

    static JsonNode parse(String text) {
        if (text == null || text.isBlank()) {
            return MissingNode.getInstance();
        }
        try {
            return JSON.readTree(text);
        } catch (JsonProcessingException e) {
            return MissingNode.getInstance();
        }
    }

    private static String toJson(Object body) {
        try {
            return JSON.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    @Override
    public void close() {
        request.dispose();
    }
}
