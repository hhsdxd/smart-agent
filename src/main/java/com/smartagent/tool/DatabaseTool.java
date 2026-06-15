package com.smartagent.tool;

import com.smartagent.event.ToolCallRecorder;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DatabaseTool {

    private final JdbcTemplate jdbc;
    private final ToolCallRecorder recorder;

    public DatabaseTool(JdbcTemplate jdbc, ToolCallRecorder recorder) {
        this.jdbc = jdbc;
        this.recorder = recorder;
    }

    @Tool("查询系统数据库。传入SQL SELECT语句，返回查询结果。表：products(商品), orders(订单), users(用户)")
    public String queryDatabase(@P("SQL SELECT语句") String sql) {
        long start = System.currentTimeMillis();
        try {
            String trimmed = sql.trim().toUpperCase();
            if (!trimmed.startsWith("SELECT")) {
                recorder.record("queryDatabase", sql, "非SELECT语句被拒绝", System.currentTimeMillis() - start);
                return "仅支持SELECT查询";
            }
            if (trimmed.contains("DROP") || trimmed.contains("DELETE")
                    || trimmed.contains("UPDATE") || trimmed.contains("INSERT")
                    || trimmed.contains("ALTER") || trimmed.contains("CREATE")) {
                recorder.record("queryDatabase", sql, "危险操作被拒绝", System.currentTimeMillis() - start);
                return "不允许修改操作";
            }

            List<Map<String, Object>> rows = jdbc.queryForList(sql);
            if (rows.isEmpty()) {
                recorder.record("queryDatabase", sql, "0条结果", System.currentTimeMillis() - start);
                return "查询结果为空";
            }

            StringBuilder sb = new StringBuilder();
            sb.append(rows.size()).append(" 条记录:\n");
            for (int i = 0; i < Math.min(rows.size(), 20); i++) {
                sb.append(i + 1).append(". ").append(rows.get(i)).append("\n");
            }
            if (rows.size() > 20) sb.append("...(仅显示前20条)");

            String result = sb.toString();
            recorder.record("queryDatabase", sql, rows.size() + "条记录", System.currentTimeMillis() - start);
            return result;
        } catch (Exception e) {
            recorder.record("queryDatabase", sql, "ERROR: " + e.getMessage(), System.currentTimeMillis() - start);
            return "查询出错: " + e.getMessage();
        }
    }
}
