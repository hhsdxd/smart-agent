package com.smartagent.config;

import com.smartagent.tool.CalculatorTool;
import com.smartagent.tool.DatabaseTool;
import com.smartagent.tool.HttpTool;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class AgentConfig {

    @Value("${langchain4j.open-ai.streaming-chat-model.base-url}")
    private String baseUrl;

    @Value("${langchain4j.open-ai.streaming-chat-model.api-key}")
    private String apiKey;

    @Value("${langchain4j.open-ai.streaming-chat-model.model-name}")
    private String modelName;

    @Value("${langchain4j.open-ai.streaming-chat-model.temperature}")
    private Double temperature;

    @Value("${langchain4j.open-ai.streaming-chat-model.max-tokens}")
    private Integer maxTokens;

    @Value("${langchain4j.open-ai.streaming-chat-model.timeout}")
    private java.time.Duration timeout;

    @Bean
    public StreamingChatLanguageModel streamingChatLanguageModel() {
        return OpenAiStreamingChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .timeout(timeout)
                .build();
    }

    public interface CustomerAgent {
        @SystemMessage("""
                你是智能客服助手。你可以使用以下工具：
                - calculate: 执行数学计算
                - httpGet: 查询外部实时信息（天气、名言、GitHub）
                - queryDatabase: 查询系统中的订单、用户、商品

                规则：
                1. 涉及精确计算时必须调用 calculate
                2. 涉及天气、实时数据时调用 httpGet
                3. 涉及订单、用户、商品时调用 queryDatabase
                4. 超出能力范围时诚实告知
                5. 回答简洁，不啰嗦
                """)
        TokenStream chat(@MemoryId String conversationId, @UserMessage String message);
    }

    /**
     * 记忆存储 — 优先Redis，不可用时自动回退内存
     */
    @Bean
    @Primary
    public ChatMemoryStore chatMemoryStore(
            @Autowired(required = false) RedisChatMemoryStore redisStore) {
        if (redisStore != null) {
            return redisStore;
        }
        return new InMemoryChatMemoryStore();
    }

    @Bean
    public CustomerAgent customerAgent(StreamingChatLanguageModel model,
                                        ChatMemoryStore memoryStore,
                                        CalculatorTool calculatorTool,
                                        HttpTool httpTool,
                                        DatabaseTool databaseTool) {
        return AiServices.builder(CustomerAgent.class)
                .streamingChatLanguageModel(model)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(20)
                        .chatMemoryStore(memoryStore)
                        .build())
                .tools(calculatorTool, httpTool, databaseTool)
                .build();
    }
}
