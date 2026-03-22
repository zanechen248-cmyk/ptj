# Divination Web

一个以前后端分离架构为基础、面向 AI Native 体验设计的占卜 Web 项目。

当前阶段先完成项目定义与工程规范，后续再进入信息架构、交互设计、前后端实现与 Skill 沉淀。

## 文档入口

- [PRD.md](/Users/chenshize/ptj/PRD.md)
- [HARNESS_ENGINEER.md](/Users/chenshize/ptj/HARNESS_ENGINEER.md)

## 目录结构

- [frontend](/Users/chenshize/ptj/frontend)
- [backend](/Users/chenshize/ptj/backend)
- [skills](/Users/chenshize/ptj/skills)
- [examples](/Users/chenshize/ptj/examples)

## 当前技术方向

- 前端：Node.js 生态，建议采用 React + Next.js 或 Vite + React
- 后端：Java Spring Boot
- 架构：前后端分离
- AI 能力：基于大模型生成占卜解读
- 知识体系：首期支持易学体系、塔罗体系

## 项目目标

打造一个 UI 极简、气质高级、交互克制的在线占卜产品。用户输入问题，选择占卜体系后，即可获得结构化、富有仪式感且具备解释深度的 AI 占卜结果。

## 当前 MVP

首版 MVP 已包含：

- Node.js 前端服务与静态页面
- 问题输入、体系选择、结果渲染
- 与正式后端契约对齐的 `/api/divinations`
- Spring Boot 后端骨架、Skill 编排与 OpenAI 接口预留
- 易学与塔罗两套 Skill 初版

## 本地运行

### 1. 运行前端

前端不依赖额外安装，直接启动：

```bash
cd frontend
npm start
```

默认访问：

```text
http://localhost:3000
```

### 2. 接真实后端

当前前端默认使用内置 mock 响应。  
如果接入真实后端，则支持两种模型调用方式：

- 服务端环境变量提供 `OPENAI_API_KEY`
- 用户在前端页面中临时输入自己的 OpenAI API Key

如果你后续启动了 Spring 后端，可以这样接入：

```bash
cd frontend
BACKEND_ORIGIN=http://localhost:8080 npm start
```

### 3. 运行后端

后端已按 Spring Boot Maven 项目写好，当前本机已经补齐 Java 与 Maven，可直接启动：

```bash
cd backend
mvn spring-boot:run
```

### 4. OpenAI 配置

如果你希望由服务端统一调用 OpenAI，可以在启动后端前配置：

```bash
export OPENAI_API_KEY="你的 OpenAI API Key"
export OPENAI_MODEL="gpt-5-mini"
```

然后再启动后端。

如果你希望由用户自己提供 Key，则不用提前配置服务端 Key，直接在前端勾选“使用我自己的 Key”并输入即可。

## 安全提示

- 当前前端不会自动持久化用户输入的 OpenAI Key
- 当前实现会把 Key 作为本次请求体发送给后端，仅用于当前调用
- 正式上线时必须使用 HTTPS
- 正式上线时应避免日志打印请求体，并明确隐私与密钥处理策略
