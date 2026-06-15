package com.smartagent.event;

/**
 * 单次工具调用记录
 */
public class ToolCallRecord {
    private String toolName;
    private String arguments;
    private String result;
    private long durationMs;

    public ToolCallRecord() {}

    public ToolCallRecord(String toolName, String arguments, String result, long durationMs) {
        this.toolName = toolName;
        this.arguments = arguments;
        this.result = result;
        this.durationMs = durationMs;
    }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }
    public String getArguments() { return arguments; }
    public void setArguments(String arguments) { this.arguments = arguments; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    @Override
    public String toString() {
        return toolName + "(" + arguments + ") -> " + result + " (" + durationMs + "ms)";
    }
}
