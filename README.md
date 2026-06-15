# Smart Agent — 智能客服Agent系统

基于 **LangChain4j + 通义千问 + Spring Boot + Redis** 的 AI Agent 应用。

## 功能

- 🤖 **AI对话**：SSE流式输出，多轮会话记忆
- 🔧 **Function Calling**：Agent可自主调用3类工具
  - `calculate` — 数学计算
  - `httpGet` — 外部实时数据（天气/名言）
  - `queryDatabase` — 数据库查询（H2示例数据）
- 💬 **会话管理**：Redis持久化记忆，创建/切换/删除会话
- 🎨 **Web界面**：Vue 3 + Element Plus 聊天UI

## 技术栈

| 层 | 技术 |
|------|------|
| LLM | 通义千问 qwen-turbo（免费额度，OpenAI兼容） |
| Agent框架 | LangChain4j 1.0.0-beta3 |
| 后端 | Spring Boot 3.4.5 + JDK 17 |
| 记忆 | Redis（ChatMemoryStore） |
| 演示数据库 | H2（内存数据库，含示例商品/订单/用户数据） |
| 前端 | Vue 3 + Element Plus + Vite |
| 部署 | Docker Compose |

## 快速启动

### 1. 环境要求

- JDK 17+
- Node.js 18+
- Redis（可选，Docker Compose自带）

### 2. 配置API Key

```bash
# 通义千问 Key: https://dashscope.console.aliyun.com/apiKey
export LLM_API_KEY="sk-your-key-here"
```

### 3. 启动后端

```bash
cd smart-agent
./mvnw spring-boot:run
# 启动在 http://localhost:8083
```

### 4. 启动前端

```bash
cd smart-agent/frontend
npm install
npm run dev
# 启动在 http://localhost:3000
```

### 5. Docker 部署

```bash
cd smart-agent
LLM_API_KEY="sk-your-key" docker-compose up -d
# 访问 http://localhost:8083
```

## API

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/chat/send` | SSE流式对话 |
| GET | `/api/conversations` | 列出所有会话 |
| POST | `/api/conversations` | 创建新会话 |
| DELETE | `/api/conversations/{id}` | 删除会话 |
| GET | `/api/conversations/{id}/messages` | 获取会话消息 |
| GET | `/api/chat/health` | 健康检查 |

## 项目结构

```
smart-agent/
├── src/main/java/com/smartagent/
│   ├── SmartAgentApplication.java
│   ├── config/
│   │   ├── AgentConfig.java          # Agent定义 + 工具绑定 + 记忆
│   │   ├── RedisChatMemoryStore.java # Redis记忆存储
│   │   └── DataInitializer.java      # H2示例数据
│   ├── controller/
│   │   ├── ChatController.java       # SSE流式对话
│   │   └── ConversationController.java # 会话管理
│   ├── tool/
│   │   ├── CalculatorTool.java       # 计算器
│   │   ├── HttpTool.java             # HTTP请求
│   │   └── DatabaseTool.java         # 数据库查询
│   └── model/
│       └── ChatRequest.java
├── frontend/                         # Vue 3 + Element Plus
│   └── src/
│       ├── App.vue                   # 聊天界面
│       └── api/agent.js              # API封装（SSE）
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```
