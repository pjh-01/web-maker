# AI Coding Agent Guidelines for Web-Maker

## Architecture Overview
Web-Maker is a full-stack Java Spring Boot + Vue.js application that generates web pages using AI (LangChain4j with DeepSeek API). Backend handles AI code generation and file saving; frontend provides user interface for prompts and results.

- **Backend**: Spring Boot (port 8123, context `/api`), MySQL database, MyBatis-Flex ORM, LangChain4j for AI integration
- **Frontend**: Vue 3 + Vite (default port 5173), Ant Design Vue UI, Pinia state management, auto-generated OpenAPI client
- **Code Generation**: Two modes - HTML (single file) and MULTI_FILE (index.html + style.css + script.js), saved to `tmp/code_output/`

## Key Workflows
- **Backend Development**: Use `./mvnw spring-boot:run` to start. Requires MySQL database setup (see `src/main/resources/sql/create_table.sql`)
- **Frontend Development**: Run `npm install && npm run dev` in `frontend/web-maker-frontend/`. API calls proxy to `http://localhost:8123/api`
- **API Documentation**: Access Knife4j docs at `/api/doc.html` when backend is running
- **Code Generation**: AI responses parsed from markdown code blocks (see `src/main/resources/static/LLM response example.txt` for format)

## Project Conventions
- **Backend Patterns**: Use `@Autowired` for dependency injection, `@AuthCheck` for admin endpoints, `ThrowUtils.throwIf()` for validation
- **ORM**: MyBatis-Flex with entity classes in `model/entity/`, mappers in `mapper/`, services in `service/`
- **AI Integration**: LangChain4j services use `@SystemMessage(fromResource = "...")` for prompts in `resources/prompt/`
- **File Saving**: Generated code saved via `CodeFileSaver` to timestamped directories under `tmp/code_output/`
- **Frontend**: Use `request.ts` for API calls, Pinia stores in `stores/`, Vue Router in `router/index.ts`
- **Build**: Backend uses Maven, frontend uses npm scripts (`npm run build` for production)

## Integration Points
- **Database**: MySQL connection configured in `application.yml` (update credentials as needed)
- **AI APIs**: Configured in `application.yml` (currently DeepSeek, supports streaming)
- **Cross-Origin**: Frontend calls backend APIs directly (no CORS issues in dev)
- **File Storage**: Generated files stored locally in `tmp/` - consider cloud storage for production

## Common Patterns
- **Error Handling**: Use `BusinessException` with `ErrorCode` enums, `ResultUtils.success/error()` for responses
- **Validation**: `ThrowUtils.throwIf()` for preconditions, `@Valid` on DTOs
- **Logging**: SLF4J with `@Slf4j` annotation
- **Code Parsing**: `CodeParser.parseHtmlCode()` and `parseMultiFileCode()` extract code from AI markdown responses
- **Streaming**: Use Reactor `Flux<String>` for real-time AI responses, collect chunks before parsing/saving

Reference key files: `pom.xml` (dependencies), `application.yml` (config), `AiCodeGeneratorFacade.java` (core logic), `request.ts` (frontend API), `router/index.ts` (frontend routes)</content>
<parameter name="filePath">D:\Code\Java\web-maker\AGENTS.md
