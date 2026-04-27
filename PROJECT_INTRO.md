# Web Maker 项目介绍

## 一、项目概述

Web Maker 是一个基于 AI 的网页 / 应用生成平台。用户可以通过自然语言描述需求，由系统调用大模型生成前端页面代码，并将生成结果保存、预览、部署和管理。项目目前支持原生 HTML、多文件前端项目以及 Vue 项目生成能力，并围绕应用创建、对话历史、代码落盘、构建部署、用户管理和内容监管形成了一套完整的后端与前端系统。

项目采用前后端分离架构：后端基于 Spring Boot 提供业务接口和 AI 生成能力，前端基于 Vue 3 + Vite 提供应用创建、聊天生成、应用管理、预览和用户交互页面。

## 二、项目目标

项目的核心目标是降低网页开发门槛，让用户可以通过“对话式需求描述”快速生成可运行的网页或前端项目。

具体目标包括：

- 让用户通过 Prompt 创建应用，并持续通过对话迭代应用代码。
- 支持不同代码生成类型，包括 HTML、多文件项目和 Vue 项目。
- 保存完整对话历史，支持按应用隔离和回溯上下文。
- 支持生成代码的保存、预览、截图、下载和部署。
- 可以进入编辑模式，选中生成网页元素进行局部修改。具体方式为携带待修改元素的选择器和修改需求作为prompt，AI 生成新的代码片段并替换原有元素。
- 支持管理员对应用和聊天内容进行监管。
- 为后续 Agent 化代码生成、工具调用和可视化编辑打基础。

## 三、技术栈

后端技术栈：

- Java 21
- Spring Boot 3.5.11
- Spring MVC
- MyBatis-Flex
- MySQL
- Redis / Spring Session Redis
- LangChain4j
- Hutool
- Caffeine 本地缓存
- Knife4j / OpenAPI
- Selenium / WebDriverManager
- Maven

前端技术栈：

- Vue 3
- Vite 7
- TypeScript
- Vue Router
- Pinia
- Ant Design Vue
- Axios
- Markdown-it
- Highlight.js
- DOMPurify
- OpenAPI TypeScript SDK 生成

## 四、核心功能

### 1. 用户系统

项目提供基础用户能力，包括：

- 用户注册
- 用户登录 / 登出
- 获取当前登录用户
- 修改个人信息
- 上传用户头像
- 管理员用户管理
- 基于 Session + Redis 的登录状态管理

用户角色分为普通用户和管理员，后端通过 `@AuthCheck` 注解和 AOP 拦截器完成权限校验。

### 2. 应用管理

应用是项目的核心业务实体。每个应用包含应用名称、封面、初始化 Prompt、代码生成类型、部署标识、创建用户、优先级等信息。

主要能力包括：

- 创建应用
- 修改应用信息
- 删除应用
- 查询自己的应用列表
- 查询精选应用列表
- 管理员查询和管理所有应用
- 部署应用并生成访问路径

应用级别的数据隔离是系统的重要设计：普通用户只能操作自己创建的应用，管理员可以管理所有应用。

### 3. AI 代码生成

项目通过 LangChain4j 接入大模型，并封装了 `AiCodeGeneratorService`、`AiCodeGeneratorServiceFactory` 和 `AiCodeGeneratorFacade` 等模块。

AI 生成能力包括：

- 根据用户 Prompt 生成 HTML 代码
- 生成多文件前端代码
- 生成 Vue 项目代码
- 支持流式响应
- 支持按应用维护独立对话记忆
- 支持工具调用能力，例如文件写入、读取、修改、删除和目录读取

生成后的代码会进入解析和保存流程：

1. 用户输入需求。
2. 后端校验应用权限。
3. 保存用户消息。
4. 调用 AI 流式生成代码。
5. 前端实时接收并展示生成过程。
6. 后端拼接完整 AI 输出。
7. 解析代码内容。
8. 将代码保存到静态资源目录。
9. 保存 AI 回复或错误信息到对话历史。

### 4. 对话历史管理

项目设计了 `chat_history` 表，用于持久化保存每个应用的对话记录。

支持的消息类型包括：

- `user`：用户消息
- `ai`：AI 正常回复
- `ai_error`：AI 回复失败时记录的错误信息

对话历史能力包括：

- 用户发送消息时保存用户消息
- AI 成功回复后保存 AI 消息
- AI 回复失败时保存错误信息
- 按应用隔离对话历史
- 删除应用时关联删除该应用的历史记录
- 应用创建者和管理员可以查看某个应用的历史消息
- 管理员可以分页查看所有应用的对话历史
- AI Service 初始化时可将历史消息加载到 ChatMemory 中作为上下文

对话查询采用类似聊天软件的加载方式：默认加载最新消息，并支持向前加载更早的历史记录。

### 5. 代码解析与保存

AI 生成的内容并不直接作为最终文件保存，而是经过解析器和保存器处理。

相关模块包括：

- `CodeParser`
- `HtmlParser`
- `MultiFileParser`
- `CodeParserExecutor`
- `CodeSaver`
- `HtmlSaver`
- `MultiFileSaver`
- `CodeSaverExecutor`

这种设计将“AI 输出格式解析”和“文件落盘”解耦，便于后续扩展更多代码生成类型。

### 6. Vue 项目构建

项目提供了 Vue 项目构建能力：

- 检查 Vue 项目目录
- 检查最小启动文件 `package.json`
- 执行 `npm install`
- 执行 `npm run build`
- 使用独立线程执行构建，避免阻塞主流程
- 使用 Hutool `RuntimeUtil` 和 Java `Process` 封装命令执行
- 支持命令超时控制

相关模块：

- `CommandExecutor`
- `VueProjectBuilder`

### 7. 应用预览、截图和下载

项目支持生成结果的静态访问和预览。后端将生成代码保存到 `src/main/resources/static` 下，并通过 Spring 静态资源配置暴露访问。

项目还集成了 Selenium 和 WebDriverManager，用于网页截图等能力，为应用封面生成、预览图生成或自动化检测提供基础。

下载能力由 `ProjectDownloadService` 相关模块支持，可用于导出生成项目。

### 8. 前端功能

前端项目位于 `frontend/web-maker-frontend`，是一个独立的 Vue 3 工程。

主要页面包括：

- 首页
- 应用聊天生成页
- 应用编辑页
- 应用管理页
- 聊天记录管理页
- 用户个人页
- 登录 / 注册页
- 关于页

主要组件包括：

- 应用列表
- 精选应用列表
- Prompt 输入框
- 应用聊天面板
- 应用 Web 预览
- Markdown 聊天渲染
- 全局头部
- 登录注册弹窗

前端通过 Axios 请求后端接口，并通过 OpenAPI 生成 TypeScript API 调用代码，降低接口维护成本。

## 五、系统架构

整体架构可以分为五层：

```text
前端展示层
Vue 3 / Vite / Ant Design Vue

接口层
UserController / AppController / ChatHistoryController

业务服务层
UserService / AppService / ChatHistoryService / ProjectDownloadService

AI 与代码生成核心层
AiCodeGeneratorFacade / AiCodeGeneratorServiceFactory / Parser / Saver / Tools / Builder

数据与基础设施层
MySQL / Redis / Static Files / Selenium / Local File System
```

核心调用链：

```text
用户输入 Prompt
  -> 前端发送聊天请求
  -> AppController 校验参数和登录态
  -> AppService 校验应用权限
  -> ChatHistoryService 保存用户消息
  -> AiCodeGeneratorFacade 调用 AI 生成
  -> AiCodeGeneratorServiceFactory 获取对应应用的 AI Service
  -> LangChain4j 流式生成内容
  -> StreamHandler 处理流式消息
  -> Parser 解析 AI 输出
  -> Saver 保存代码文件
  -> ChatHistoryService 保存 AI 回复
  -> 前端展示生成过程和预览结果
```

## 六、数据库设计

当前主要包含三张业务表：

### 1. user

用于保存用户账号、密码、昵称、头像、简介、角色和时间字段。

核心字段：

- `id`
- `userAccount`
- `userPassword`
- `userName`
- `userAvatar`
- `userProfile`
- `userRole`
- `editTime`
- `createTime`
- `updateTime`
- `isDelete`

### 2. app

用于保存用户创建的应用信息。

核心字段：

- `id`
- `appName`
- `cover`
- `initPrompt`
- `codeGenType`
- `deployKey`
- `deployedTime`
- `priority`
- `userId`
- `editTime`
- `createTime`
- `updateTime`
- `isDelete`

### 3. chat_history

用于保存应用维度的完整对话历史。

核心字段：

- `id`
- `message`
- `messageType`
- `appId`
- `userId`
- `createTime`
- `updateTime`
- `isDelete`

## 七、项目目录结构

后端核心目录：

```text
src/main/java/com/pjh/webmaker
├─ ai                  AI Service、模型路由、消息模型、工具调用
├─ annotation          权限注解
├─ aop                 权限拦截器
├─ common              通用响应、分页、删除请求
├─ config              跨域、JSON、Redis、模型配置
├─ constant            常量
├─ controller          用户、应用、对话历史接口
├─ core                AI 生成主流程、流处理、构建器
├─ exception           统一异常处理
├─ generator           MyBatis-Flex 代码生成器
├─ mapper              数据访问层
├─ model               DTO、Entity、Enum、VO
├─ parser              AI 输出解析器
├─ saver               代码保存器
├─ service             业务服务接口与实现
└─ util                工具类
```

前端核心目录：

```text
frontend/web-maker-frontend/src
├─ api                 OpenAPI 生成的接口调用代码
├─ assets              静态资源
├─ components          通用组件
├─ config              前端配置
├─ layouts             页面布局
├─ pages               页面
├─ router              路由
├─ stores              Pinia 状态管理
└─ utils               工具函数
```

## 八、项目亮点

### 1. 从 Prompt 到可运行网页的完整闭环

项目不是只调用 AI 返回文本，而是完成了从用户需求、AI 生成、代码解析、文件保存、预览访问到部署的完整链路。

### 2. 应用级别的对话隔离

每个应用都有独立的对话历史和 AI 记忆上下文，避免不同应用之间的上下文污染。

### 3. 流式生成体验

后端通过流式接口返回 AI 生成过程，前端可以实时展示生成内容，提升交互体验。

### 4. 多种生成模式

系统支持 HTML、多文件项目和 Vue 项目，为后续扩展 React、UniApp、小程序等模式预留了空间。

### 5. 工具调用能力

项目引入文件写入、读取、修改、删除和目录读取等工具，为 Agent 化代码生成提供基础。

### 6. 构建与部署能力

系统不只保存源码，还支持 Vue 项目构建、静态部署和访问路径生成，使生成结果更接近真实可交付应用。

### 7. 后台监管能力

管理员可以管理应用和查看所有对话历史，便于内容审核和平台运营。

## 九、运行方式

后端运行：

```bash
mvn spring-boot:run
```

后端默认配置：

- 服务端口：`8123`
- API 前缀：`/api`
- MySQL 数据库：`web-maker`
- Redis：`localhost:6379`

前端运行：

```bash
cd frontend/web-maker-frontend
npm install
npm run dev
```

前端构建：

```bash
npm run build
```

## 十、后续可扩展方向

项目后续可以继续增强：

- 支持更多前端技术栈，例如 React、Next.js、小程序等。
- 增强 AI Agent 的自主修改、运行、报错修复能力。
- 增加在线代码编辑器和文件树。
- 增加构建日志实时推送。
- 增加应用版本管理和回滚能力。
- 增加团队协作和应用分享能力。
- 引入更完善的内容安全审核机制。
- 将生成、构建、部署流程拆分为异步任务队列。

## 十一、总结

Web Maker 是一个围绕 AI 代码生成构建的全栈项目。它将用户系统、应用管理、AI 对话、代码生成、历史记忆、文件保存、项目构建、预览部署和后台监管整合到同一个平台中，形成了一个较完整的 AI 应用生成系统。

当前项目已经具备从自然语言需求到可访问网页的核心闭环，同时也保留了较强的扩展能力，适合作为 AI Code Generation、AI Agent、低代码生成平台或智能网页生成器的基础项目继续迭代。
