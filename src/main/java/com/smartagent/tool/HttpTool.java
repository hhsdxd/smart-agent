package com.smartagent.tool;

import com.smartagent.event.ToolCallRecorder;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;

@Component
public class HttpTool {

    private static final Set<String> ALLOWED_HOSTS = Set.of(
            "wttr.in", "api.open-meteo.com", "v1.hitokoto.cn", "api.github.com"
    );

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final ToolCallRecorder recorder;

    public HttpTool(ToolCallRecorder recorder) {
        this.recorder = recorder;
    }

    @Tool("查询外部实时公开信息（天气、名言等）。传入完整HTTPS URL，仅支持白名单域名。")
    public String httpGet(@P("完整URL地址") String url) {
        long start = System.currentTimeMillis();
        try {
            URI uri = URI.create(url);
            String host = uri.getHost();
            if (host == null || ALLOWED_HOSTS.stream().noneMatch(host::endsWith)) {
                String msg = "不允许访问该域名: " + host;
                recorder.record("httpGet", url, msg, System.currentTimeMillis() - start);
                return msg;
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(uri).timeout(Duration.ofSeconds(10)).GET().build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                String body = response.body();
                if (body.length() > 2000) body = body.substring(0, 2000) + "...";
                recorder.record("httpGet", url, body.substring(0, Math.min(body.length(), 200)), System.currentTimeMillis() - start);
                return body;
            }
            recorder.record("httpGet", url, "HTTP " + response.statusCode(), System.currentTimeMillis() - start);
            return "请求失败: " + response.statusCode();
        } catch (Exception e) {
            recorder.record("httpGet", url, "ERROR: " + e.getMessage(), System.currentTimeMillis() - start);
            return "请求出错: " + e.getMessage();
        }
    }
}
