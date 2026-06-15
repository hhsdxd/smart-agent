package com.smartagent.event;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 工具调用记录器（单请求模式，演示项目够用）
 */
@Component
public class ToolCallRecorder {

    private final AtomicReference<List<ToolCallRecord>> current = new AtomicReference<>();

    /** 开始新请求（ChatController调用） */
    public void begin() {
        current.set(Collections.synchronizedList(new ArrayList<>()));
    }

    /** 工具调用时记录（任意线程调用） */
    public void record(String toolName, String arguments, String result, long durationMs) {
        List<ToolCallRecord> list = current.get();
        if (list != null) {
            list.add(new ToolCallRecord(toolName, arguments, result, durationMs));
        }
    }

    /** 取出并清空记录 */
    public List<ToolCallRecord> drain() {
        List<ToolCallRecord> list = current.getAndSet(null);
        return list != null ? new ArrayList<>(list) : Collections.emptyList();
    }
}
