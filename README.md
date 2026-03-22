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
- Spring Boot 后端骨架与模拟占卜编排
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

如果你后续启动了 Spring 后端，可以这样接入：

```bash
cd frontend
BACKEND_ORIGIN=http://localhost:8080 npm start
```

### 3. 运行后端

后端已按 Spring Boot Maven 项目写好，但本机当前尚未安装 Java 与 Maven，因此暂时无法直接启动。

环境补齐后可执行：

```bash
cd backend
mvn spring-boot:run
```
