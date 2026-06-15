package com.smartagent.controller;

import com.smartagent.config.AgentConfig.CustomerAgent;
import com.smartagent.event.ToolCallRecorder;
import com.smartagent.event.ToolCallRecord;
import com.smartagent.model.ChatRequest;
import dev.langchain4j.service.TokenStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private final CustomerAgent customerAgent;
    private final ToolCallRecorder toolRecorder;

    public ChatController(CustomerAgent customerAgent, ToolCallRecorder toolRecorder) {
        this.customerAgent = customerAgent;
        this.toolRecorder = toolRecorder;
    }

    @PostMapping(value = "/send", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sendMessage(@RequestBody ChatRequest request) {
        String conversationId = request.getConversationId() != null
                ? request.getConversationId()
                : UUID.randomUUID().toString().substring(0, 8);

        SseEmitter emitter = new SseEmitter(180_000L);
        toolRecorder.begin();

        TokenStream tokenStream = customerAgent.chat(conversationId, request.getMessage());

        tokenStream
                .onPartialResponse(token -> {
                    try {
                        // 每个token之间检查是否有工具调用完成
                        flushToolEvents(emitter);
                        emitter.send(SseEmitter.event()
                                .name("token")
                                .data(token));
                    } catch (IOException e) {
                        log.error("SSE send error", e);
                    }
                })
                .onCompleteResponse(response -> {
                    try {
                        // 发送剩余的工具事件
                        flushToolEvents(emitter);
                        emitter.send(SseEmitter.event()
                                .name("done")
                                .data(response.aiMessage().text()));
                        emitter.send(SseEmitter.event()
                                .name("conversationId")
                                .data(conversationId));
                        emitter.complete();
                    } catch (IOException e) {
                        log.error("SSE complete error", e);
                        emitter.completeWithError(e);
                    }
                })
                .onError(error -> {
                    log.error("Agent error", error);
                    try {
                        flushToolEvents(emitter);
                        emitter.send(SseEmitter.event()
                                .name("error")
                                .data(error.getMessage()));
                    } catch (IOException e) { /* ignore */ }
                    emitter.completeWithError(error);
                })
                .start();

        return emitter;
    }

    /**
     * 将已完成的工具调用记录推送到SSE
     */
    private void flushToolEvents(SseEmitter emitter) throws IOException {
        List<ToolCallRecord> records = toolRecorder.drain();
        for (ToolCallRecord r : records) {
            emitter.send(SseEmitter.event()
                    .name("tool_call")
                    .data(String.format("{\"tool\":\"%s\",\"args\":\"%s\",\"result\":\"%s\",\"duration\":%d}",
                            escapeJson(r.getToolName()),
                            escapeJson(r.getArguments()),
                            escapeJson(r.getResult()),
                            r.getDurationMs())));
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @GetMapping("/health")
    public String health() {
        return "OK - Smart Agent is running";
    }
}
