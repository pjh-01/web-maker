# web-maker-frontend 前端结构说明

> **维护约定**：凡在本项目中**新增、修改、删除** `src/` 下的页面、路由、组件、布局、状态、工具或 API 封装，请同步更新本文档对应章节（含路由表、依赖关系、变更记录）。  
> 文档路径：`frontend/web-maker-frontend/FRONTEND_STRUCTURE.md`（项目根目录指本前端工程根目录）。

---

## 1. 总览

```
入口 main.ts
  → App.vue（挂载 Pinia、路由、Ant Design Vue）
  → BasicLayout.vue（顶栏 + router-view）
       → 各路由页面（pages/*.vue）
```

- **全局布局**：所有通过 `router-view` 展示的页面均包在 `BasicLayout` 内（顶栏 `GlobalHeader`，无全局页脚）。
- **路由**：`src/router/index.ts` 定义路径、`meta.requiresAuth`、`meta.flushUnderHeader`（内容区顶边紧贴顶栏：对话页、个人资料编辑、应用编辑等）、`meta.homeFullBleed`（主页浅灰底、横向通栏）、懒加载与全局前置守卫（未登录跳转首页并打开登录弹窗）。

---

## 2. 路由 ↔ 页面对照表

| 路径 | 名称 | 页面文件 | 需登录 | 路由 meta 备注 |
|------|------|----------|--------|----------------|
| `/` | 主页 | `pages/HomePage.vue` | 否 | `homeFullBleed: true` |
| `/user/login` | （兼容） | 重定向到 `/` | — | — |
| `/auth` | 登录/注册 | `pages/RegisterOrLoginPage.vue` | 否 | — |
| `/profile` | 个人主页 | `pages/ProfilePage.vue` | 是 | `flushUnderHeader: true` |
| `/about` | 关于我们 | `pages/AboutPage.vue` | 否 | — |
| `/app/:id` | 应用对话 | `pages/AppChatPage.vue` | 是 | `flushUnderHeader: true` |
| `/manage` | 应用管理 | `pages/AppManagePage.vue` | 是 | — |
| `/manage/chat` | 对话管理 | `pages/ChatManagePage.vue` | 是 | — |
| `/app/edit/:id` | 应用编辑 | `pages/AppEditPage.vue` | 是 | `flushUnderHeader: true` |

---

## 3. 页面（pages）与直接依赖

### `HomePage.vue`（`/`）
- **子组件**：`AppPromptInput`、`AppList`、`FeaturedAppList`
- **职责**：标题区、创建应用输入、我的应用分页列表、精选应用分页列表
- **布局与视觉**：偏 SaaS / AI 工具气质（白与浅灰、克制主色点缀）；顶部 hero 居中（`max-width: 880px`）；下方「我的作品」「精选案例」容器 `.home-lists` **水平居中**，宽度约 **视口 3/4**（`width: 75vw`，`max-width: 1280px`），小屏铺满并收紧左右内边距

### `RegisterOrLoginPage.vue`（`/auth`）
- **子组件**：`RegisterOrLogin`

### `ProfilePage.vue`（`/profile`）
- **子组件**：无
- **API**：`getLoginUser`（`store`）、`updateUserProfile`（multipart：`userName`、`userProfile`、`avatarFile`）
- **布局**：`flushUnderHeader`；根容器无顶 padding，与顶栏紧贴
- **职责**：编辑用户名、个人简介（`userProfile`）、上传头像；保存成功后 `fetchLoginUser` 刷新全局登录态

### `AboutPage.vue`（`/about`）
- **子组件**：`About`

### `AppChatPage.vue`（`/app/:id`）
- **子组件**：`AppChatPanel`、`AppWebPreview`
- **状态**：`useLoginUserStore`（与 `appInfo.userId` 比较，仅本人可对话；`userRole === 'admin'` 时 Popover 内可操作修改/删除）；`canLoadChatHistory`（本人或管理员）用于拉取历史
- **工具/配置**：`routeParamAsString`、`API_BASE_URL`、`buildPreviewIframeUrl`（开发环境经 Vite `/__wm_code_output` 同源代理）、`previewVisualEditor`（iframe 内注入选区 + `postMessage`）
- **API**：`getAppVoById`、`deployApp`、`deleteApp` / `deleteAppAdmin`（非本人管理员删应用时）、`downloadAppSourceCode`（`responseType: blob`，zip 下载）
- **职责**：玻璃拟态顶栏（标题右侧 **生成类型** 徽标、**可视化编辑**（60px 图标）+ **下载源码** + 部署）、标题旁 Popover；主内容区 **1fr / 3fr**；左侧 `AppChatPanel` 支持 **预览选区**（`a-alert` + 发送时拼入提示词，发送后清空并退出编辑）；右侧 `AppWebPreview`：**编辑模式**下 iframe 内悬浮描边、点选后 `postMessage` 回主站；预览 URL 见 `previewIframeUrl.ts`（dev 同源 / prod 直连 API）

### `ChatManagePage.vue`（`/manage/chat`）
- **API**：`listChatHistoryVoByPageAdmin`（`chatHistoryController`）
- **状态**：`useLoginUserStore`（仅管理员）
- **职责**：与 `AppManagePage` 类似的查询表单 + 表格 + 分页；支持按应用 ID、用户 ID、消息类型、消息内容筛选；操作「进入对话」跳转 `/app/:appId`

### `AppManagePage.vue`（`/manage`）
- **API**：`listAppVoByPageAdmin`、`deleteAppAdmin`、`updateAppAdmin`
- **状态**：`useLoginUserStore`（管理员校验）
- **职责**：管理员应用表格、查询、编辑/删除/精选

### `AppEditPage.vue`（`/app/edit/:id`）
- **API**：`getAppVoById`、`updateApp`、`updateAppAdmin`
- **状态**：`useLoginUserStore`（本人或管理员）
- **工具**：`routeParamAsString`、`hasValidDeployKey`（部署密钥展示）
- **布局**：`flushUnderHeader`；根容器无顶 padding，与顶栏紧贴
- **职责**：居中玻璃拟态表单卡片；字段顺序：应用名称（必填）、封面（子路径如 `0a646b2a/x.jpg` 或 http(s)）、初始提示词、生成类型（只读）、部署密钥（只读/无密钥）；管理员额外「优先级」；底部「保存修改」

---

## 4. 布局（layouts）

### `BasicLayout.vue`
- **子组件**：`GlobalHeader`
- **内容区**：`<router-view />` 渲染当前路由页面；`route.meta.flushUnderHeader` 时 `content--flush-top`：`padding-top: 0`（顶栏占位仅靠 `margin-top:70px`，避免与顶栏之间双倍空隙）；对应页面根节点勿再加顶 padding
- **`route.meta.homeFullBleed`**：增加 `content--home`，内容区 **左右 padding 为 0**、背景 `#fafafa`，便于主页通栏与浅灰底统一

---

## 5. 全局组件（components）与依赖

| 组件 | 被谁引用 | 主要依赖 |
|------|----------|----------|
| `GlobalHeader` | `BasicLayout` | `RegisterOrLogin`、`useLoginUserStore`、`useAuthModalStore`、`userController` |
| `AppPromptInput` | `HomePage` | `addApp`（`appController`）、`vue-router`；大号多行输入、占位「有想法，就落地」、**Enter 提交 / Shift+Enter 换行**（无独立「创建应用」按钮）、快捷示例 chip |
| `AppList` | `HomePage` | `listAppVoByPage`、`deleteApp`、`config/deploy`；`cover` 经 `resolveAppCoverUrl`（子路径前拼 `screen_shot/`）；封面悬停浮层「查看对话 / 查看作品」，底部仅「编辑 / 删除」 |
| `FeaturedAppList` | `HomePage` | `listFeaturedAppVoByPage`、`config/deploy`；`cover` 同上；封面悬停浮层操作，无底部 actions |
| `RegisterOrLogin` | `GlobalHeader`（弹窗）、`RegisterOrLoginPage` | `userLogin`、`userRegister`、`useLoginUserStore` |
| `AppChatPanel` | `AppChatPage` | `POST /chatHistory/list/page/vo`（`listChatHistoryVoByCursor`）、`ChatMarkdown`、SSE；可选 `previewSelection`；首屏逻辑同上；发送时可将选区拼入 SSE 文案 |
| `AppWebPreview` | `AppChatPage` | iframe + `editMode`；`previewVisualEditor` 同源注入；`window.postMessage` 回传选中元素 |
| `ChatMarkdown` | `AppChatPanel` | `markdownRender.ts`、highlight.js 样式 |
| `About` | `AboutPage` | 本地展示内容 |
| `TheWelcome.vue` | **当前无引用** | 若未使用可考虑删除或接入首页 |

---

## 6. 状态（stores）

| Store | 用途 |
|-------|------|
| `loginUser.ts` | 登录用户信息、`fetchLoginUser` |
| `authModal.ts` | 全局登录/注册弹窗显隐（供 `request` 401、`GlobalHeader`） |
| `counter.ts` | **当前工程内未见引用**，示例/遗留 |

---

## 7. 请求与配置

| 文件 | 说明 |
|------|------|
| `request.ts` | Axios 实例、`baseURL` 引用 `config/apiBase.ts`、401 弹窗 |
| `index.html` | 引入 Google Fonts：`Noto Sans SC`、`Plus Jakarta Sans`（对话页等排版） |
| `config/apiBase.ts` | `API_BASE_URL`，与后端 `/api` 一致 |
| `config/previewIframeUrl.ts` | `buildPreviewIframeUrl`：dev 下 `/__wm_code_output/...` 同源，prod 下直连 `API_BASE_URL` |
| `config/deploy.ts` | 独立部署站点根 `http://localhost`、构建 `http://localhost/{deployKey}/`（与预览 `code_output` 区分） |
| `api/appController.ts`、`api/userController.ts`、`api/chatHistoryController.ts` | OpenAPI 生成接口 |
| `api/typings.d.ts` | 全局 `API` 类型；**请求体/查询中的 Long 主键（`id`、`appId`、`userId` 等）约定为 `string`，避免 `Number()` 精度丢失** |
| `env.d.ts` | Vite 客户端类型；扩展 `vue-router` 的 `RouteMeta`（`flushUnderHeader`、`homeFullBleed`） |

---

## 8. 工具（utils）

| 文件 | 说明 |
|------|------|
| `routeParams.ts` | `routeParamAsString`：路由 id 保持字符串，避免 Long 精度丢失 |
| `markdownRender.ts` | Markdown 渲染 + DOMPurify + highlight |
| `previewVisualEditor.ts` | 对话页 iframe 可视化选元素：注入脚本、`postMessage`；`formatSelectedForPrompt` 不含 HTML（省 token） |

---

## 9. 依赖关系简图（Mermaid）

```mermaid
flowchart TB
  subgraph entry [入口]
    main[main.ts]
    App[App.vue]
    BL[BasicLayout.vue]
  end
  main --> App --> BL
  BL --> GH[GlobalHeader.vue]
  BL --> RV[router-view]
  GH --> ROL[RegisterOrLogin.vue]

  subgraph routes [路由页面]
    HP[HomePage.vue]
    ACP[AppChatPage.vue]
    AMP[AppManagePage.vue]
    CMP[ChatManagePage.vue]
    AEP[AppEditPage.vue]
    AP[AboutPage.vue]
    PP[ProfilePage.vue]
    RLP[RegisterOrLoginPage.vue]
  end
  RV --> HP
  RV --> ACP
  RV --> AMP
  RV --> CMP
  RV --> AEP
  RV --> AP
  RV --> PP
  RV --> RLP

  HP --> API[AppPromptInput.vue]
  HP --> AL[AppList.vue]
  HP --> FAL[FeaturedAppList.vue]
  ACP --> CHAT[AppChatPanel.vue]
  ACP --> PRE[AppWebPreview.vue]
  CHAT --> CMD[ChatMarkdown.vue]
  AP --> AB[About.vue]
  RLP --> ROL
```

---

## 10. 变更记录（维护时追加行）

| 日期 | 变更摘要 |
|------|----------|
| 2026-04-04 | 初版：路由、页面、组件、布局、状态、工具与 Mermaid 依赖图 |
| 2026-04-04 | 应用卡片「查看对话/查看作品」、`deploy.ts` 部署 URL；对话页非本人禁用输入与 Tooltip |
| 2026-04-06 | 应用卡片：查看对话/查看作品改为封面悬停浮层，两按钮配色区分（蓝 / 青绿） |
| 2026-04-06 | 对话详情页视觉升级：标题区、Popover 应用信息与权限操作、字体与渐变布局 |
| 2026-04-06 | 对话页顶栏贴齐 header（`flushUnderHeader`）、去顶部分割渐变；输入改为圆角多行+回车发送；右侧预览立体层次 |
| 2026-04-06 | 对话页主区 `grid` 两列各 50%；去掉输入区快捷键说明文案 |
| 2026-04-06 | 对话页右侧预览去掉内层衬底/嵌套框，iframe 区域平铺 |
| 2026-04-06 | 应用编辑页 UI 与表单字段；后端 `AppUpdateRequest`/`Admin` 支持封面与初始提示词 |
| 2026-04-06 | 首页：加宽加高主输入、去掉侧栏创建按钮（键盘提交）、占位与列表区 75vw 居中；`homeFullBleed` + `BasicLayout` 浅灰通栏；列表/精选卡片 SaaS 化样式 |
| 2026-04-06 | 全局去掉页脚：移除 `BasicLayout` 中 `GlobalFooter`，删除 `GlobalFooter.vue` |
| 2026-04-06 | 对话页：游标历史 `listChatHistoryVoByCursor`、自动首条仅用 `initPrompt`（无 URL `first`）、预览≥2 条历史；新增管理员「对话管理」`/manage/chat` |
| 2026-04-06 | API 请求中的 Long 主键统一为字符串类型；移除对路由/接口 id 的 `Number()` 转换 |
| 2026-04-04 | 个人资料编辑、应用编辑：`flushUnderHeader` + 页面根无顶 padding，与顶栏紧贴；新增 `.cursor/rules/layout-flush-header.mdc` 约定 |
| 2026-04-04 | 对话页：`codeGenType` 为 `vue_project` 时右侧预览指向 `code_output/.../dist/index.html` |
| 2026-04-04 | 对话页顶栏：部署左侧增加「下载源码」`GET /app/download/{appId}`（zip） |
| 2026-04-04 | 对话页：标题右侧与信息 Popover 展示 `codeGenType`（中文映射） |
| 2026-04-04 | 对话页：可视化编辑（iframe 选元素、`previewVisualEditor.ts`）、Vite 代理 `__wm_code_output` |
| 2026-04-04 | 对话页预览：`onStreamDone` 在延迟结束后再更新 `_t`；`AppWebPreview` 加 key；代理响应禁用强缓存 |
| 2026-04-04 | 对话页主区左右列宽改为 `1fr / 3fr` |
| 2026-04-04 | 首页卡片与应用编辑：`cover` 为子路径时 `resolveAppCoverUrl` 拼 `screen_shot/` 再请求 |
