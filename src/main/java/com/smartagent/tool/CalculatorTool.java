package com.smartagent.tool;

import com.smartagent.event.ToolCallRecorder;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;

@Component
public class CalculatorTool {

    private final ToolCallRecorder recorder;

    public CalculatorTool(ToolCallRecorder recorder) {
        this.recorder = recorder;
    }

    @Tool("执行数学计算。输入数学表达式，返回计算结果。支持 + - * / % 和 Math 函数。")
    public double calculate(@P("数学表达式") String expression) {
        long start = System.currentTimeMillis();
        try {
            ScriptEngine engine = new ScriptEngineManager().getEngineByName("JavaScript");
            if (engine == null) {
                double nan = Double.NaN;
                recorder.record("calculate", expression, "NaN (no JS engine)", System.currentTimeMillis() - start);
                return nan;
            }
            Object result = engine.eval(expression);
            double value = result instanceof Number num ? num.doubleValue() : Double.parseDouble(result.toString());
            recorder.record("calculate", expression, String.valueOf(value), System.currentTimeMillis() - start);
            return value;
        } catch (Exception e) {
            recorder.record("calculate", expression, "ERROR: " + e.getMessage(), System.currentTimeMillis() - start);
            return Double.NaN;
        }
    }
}
