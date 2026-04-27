# AI Coding Agent Guidelines for web-maker-frontend

## Architecture Overview
- **Framework**: Vue 3 + TypeScript + Vite SPA with Vue Router and Pinia state management
- **UI Library**: Ant Design Vue (imported globally in `main.ts`)
- **API Integration**: Auto-generated TypeScript clients from OpenAPI spec at `http://localhost:8123/api/v3/api-docs/default` using `@umijs/openapi`
- **Authentication**: Cookie-based session management with automatic 401 redirect to `/user/login` (see `src/request.ts` interceptor)
- **Layout Structure**: Fixed header (`GlobalHeader.vue`) with router-view content in `BasicLayout.vue`（无全局页脚）

## Key Workflows
- **Development Server**: `npm run dev` (Vite with hot reload)
- **Build**: `npm run build` (includes TypeScript checking via `vue-tsc`)
- **Linting**: `npm run lint` (ESLint with auto-fix)
- **Formatting**: `npm run format` (Prettier on `src/`)
- **API Regeneration**: `npm run openapi2ts` after backend schema changes (updates `src/api/` and `src/api/typings.d.ts`)

## Project-Specific Patterns
- **API Calls**: Use generated functions from `src/api/userController.ts` (e.g., `getLoginUser()`, `userLogin()`) with custom axios instance from `src/request.ts`
- **State Management**: Pinia stores in `src/stores/` (e.g., `useLoginUserStore` fetches user data on app init in `App.vue`)
- **Routing**: Routes defined in `src/router/index.ts` with Chinese names; lazy-load non-critical pages
- **Component Organization**: Pages in `src/pages/`, reusable components in `src/components/`, layouts in `src/layouts/`
- **Error Handling**: API responses use `{code, data, message}` structure; success is `code === 0`
- **Styling**: Scoped styles in components; global Ant Design reset CSS imported
- **Path Aliases**: `@/` maps to `src/` (configured in `vite.config.ts` and `tsconfig.json`)

## Integration Points
- **Backend URL**: `http://localhost:8123/api` (ensure backend is running for API calls)
- **External Dependencies**: Axios for HTTP, Ant Design for UI components
- **Build Tools**: Vite for bundling, ESLint + Prettier for code quality

## Examples
- Add new API endpoint: Run `npm run openapi2ts`, then import from `src/api/index.ts`
- Handle login state: Use `useLoginUserStore` to access `loginUser` ref and call `fetchLoginUser()`
- Create new page: Add route in `src/router/index.ts`, create component in `src/pages/`, use in router-view</content>
<parameter name="filePath">D:\Code\Java\web-maker\frontend\web-maker-frontend\AGENTS.md
