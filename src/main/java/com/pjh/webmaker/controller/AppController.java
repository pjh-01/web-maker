package com.pjh.webmaker.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.mybatisflex.core.paginate.Page;
import com.pjh.webmaker.annotation.AuthCheck;
import com.pjh.webmaker.common.BaseResponse;
import com.pjh.webmaker.common.DeleteRequest;
import com.pjh.webmaker.common.ResultUtils;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.constant.UserConstant;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.model.dto.app.*;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.model.vo.AppVO;
import com.pjh.webmaker.ratelimiter.annotation.RateLimit;
import com.pjh.webmaker.ratelimiter.enums.RateLimitType;
import com.pjh.webmaker.service.AppService;
import com.pjh.webmaker.service.ProjectDownloadService;
import com.pjh.webmaker.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.File;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用 控制层。
 *
 * @author <a href="https://mybatis-flex.com/">庞嘉豪</a>
 */
@RestController
@RequestMapping("/app")
public class AppController {

    @Autowired
    private AppService appService;

    @Autowired
    private UserService userService;

    @Resource
    private ProjectDownloadService downloadService;

    /**
     * 前端发送用户输入和应用id过来，后端校验参数和权限后，调用appService的chatToGenCode方法，返回一个代码流给前端，前端可以边接收边展示代码生成的过程
     * 注意：
     * 1.要使用Get方法
     * 2.若返回类型为Flux<String>会丢失空格，需要使用Flux<ServerSentEvent<String>>把数据封转起来避免丢失
     * 3.produces参数指定 HTTP 响应的 Content-Type（内容类型），告诉客户端（浏览器或前端）服务器返回的数据格式是什么，以及应该如何处理这些数据。
     * 等价于“当请求 /chat 接口时，请将响应头的 Content-Type 设置为 text/event-stream”，这样前端就知道这是一个事件流，可以逐步接收和处理数据，而不是等待整个响应完成。
     *
     * @param userMessage
     * @param appId
     * @param request
     * @return 流式结果
     * ——Flux 是 Project Reactor 框架（Spring WebFlux 默认使用）里的核心类，表示 0 到 N 个元素的异步序列，可以理解为管道
     * AI 每生成一个词 / 一段代码，就会从这个管道里流出来一个 String
     */
    @RateLimit(rate = 3, rateInterval = 1, limitType = RateLimitType.USER, message = "请求过于频繁，请稍后再试")
    @GetMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chatToGenCode(@RequestParam String userMessage,
                                                       @RequestParam Long appId,
                                                       HttpServletRequest request) {
        ThrowUtils.throwIf(StrUtil.isBlank(userMessage) || appId == null || appId < 0, ErrorCode.PARAMS_ERROR, "参数无效！");
        User loginUser = userService.getLoginUser(request);
        // 流式生成代码（已保存）
        Flux<String> codeFlux = appService.chatToGenCode(userMessage, appId, loginUser);
        // 转换为serverSentEvent，保持流式输出
        return codeFlux.map(// 为什么直接map而不用stream，因为flux本身就是流，不需要调用stream就可以直接进行流式操作
                chunk -> {
                    // 将结果封转为json，避免数据丢失
                    Map<String, String> map = Map.of("d", chunk);
                    String jsonCode = JSONUtil.toJsonStr(map);

                    // 浏览器的原生 EventSource API 只认识 data:、event: 这种格式的事件流
                    // 所以我们需要把数据封装成 ServerSentEvent 对象，并且把 chunk 放在 data 字段里，这样前端才能正确接收和处理这个事件流
                    // 现在返回的结果格式如下：
                    // data: {"d":"信息a"}
                    // data: {"d":" "}（正确返回空格信息）
                    // data: {"d":"信息b"}
                    return ServerSentEvent.<String>builder()
                            .data(jsonCode)
                            .build();
                }
        ).concatWith(// 流式结束时发送一个特殊事件，告诉前端代码生成完成了（防止因为异常中断导致前端误以为正常结束了）
                //concatWith 拼接两个流
                // Flux：发射 0 到 N 个元素（适合你的代码流）
                // Mono：发射 0 或 1 个元素（适合只发一次 “结束信号”）
                // 就像数据库中的int和tinyint一样，当只需要几个标识区分时，用更小的tinyint
                Mono.just(
                        // 这是在构建一个符合 W3C SSE 标准的数据帧，event 字段指定事件类型为 "done"，data 字段为空字符串表示没有数据负载，这个事件的作用是通知前端代码生成已经完成了
                        ServerSentEvent.<String>builder()
                                .event("done")
                                .data("")
                                .build()

                )
        );
    }


    @PostMapping("/deploy")
    public BaseResponse<String> deployAPP(@RequestBody AppDeployRequest appDeployRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(appDeployRequest == null, ErrorCode.PARAMS_ERROR, "请求参数错误！");
        Long appId = appDeployRequest.getAppId();
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用id错误！");
        User loginUser = userService.getLoginUser(request);
        String sourcePath = appService.deployAPP(appId, loginUser);
        return ResultUtils.success(sourcePath);
    }

    /**
     * 创建应用
     */
    @PostMapping("/add")
    public BaseResponse<Long> addApp(@RequestBody AppAddRequest appAddRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(appAddRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        Long appId = appService.createApp(appAddRequest, loginUser);
        return ResultUtils.success(appId);
    }

    /**
     * 根据 id 修改自己的应用（名称、封面链接、初始提示词等）
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateApp(@RequestBody AppUpdateRequest appUpdateRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(appUpdateRequest == null || appUpdateRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(StrUtil.isBlank(appUpdateRequest.getAppName()), ErrorCode.PARAMS_ERROR, "应用名称不能为空");
        User loginUser = userService.getLoginUser(request);
        appService.validAppAuth(appUpdateRequest.getId(), loginUser);
        App existing = appService.getById(appUpdateRequest.getId());
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR);
        existing.setAppName(appUpdateRequest.getAppName().trim());
        if (appUpdateRequest.getCover() != null) {
            existing.setCover(appUpdateRequest.getCover());
        }
        if (appUpdateRequest.getInitPrompt() != null) {
            existing.setInitPrompt(appUpdateRequest.getInitPrompt());
        }
        existing.setEditTime(LocalDateTime.now());
        boolean result = appService.updateById(existing);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    /**
     * 根据 id 删除自己的应用
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteApp(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        appService.validAppAuth(deleteRequest.getId(), loginUser);
        boolean b = appService.removeAppWithChatHistory(deleteRequest.getId());
        return ResultUtils.success(b);
    }

    /**
     * 根据 id 查看应用详情
     */
    @GetMapping("/get")
    public BaseResponse<AppVO> getAppVOById(long id, HttpServletRequest request) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        appService.validAppAuth(id, loginUser);
        App app = appService.getById(id);
        return ResultUtils.success(appService.getAppVO(app));
    }


    /**
     * 分页查询自己的应用列表（支持根据名称查询，每页最多 20 个）
     * <p>
     * Page 对象的本质：“分页信息 + 数据列表” 的容器
     * MyBatis-Flex 的 Page<T> 是一个泛型容器类，核心包含两部分信息：
     * 分页元数据：当前页码 (pageNum)、每页大小 (pageSize)、总条数 (totalRow)、总页数 (totalPage)。
     * 当前页数据列表：通过 List<T> records 字段存储具体的数据行。
     * ————即，Page=>分页信息 + List<T>数据列表
     * 所以数据脱敏处理时还需要额外引入list往appVOList中填充数据
     */
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<AppVO>> listAppVOByPage(@RequestBody AppQueryRequest appQueryRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(appQueryRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        appQueryRequest.setUserId(loginUser.getId());
        long pageNum = appQueryRequest.getPageNum();
        long pageSize = appQueryRequest.getPageSize();
        // 限制每页最多 20 个
        if (pageSize > 20) {
            pageSize = 20;
        }
        appQueryRequest.setPageSize((int) pageSize);
        appQueryRequest.setUserId(loginUser.getId());
        Page<App> appPage = appService.page(
                Page.of(pageNum, pageSize),
                appService.getQueryWrapper(appQueryRequest)
        );
        // 数据脱敏封装，app->appVO
        Page<AppVO> appVOPage = new Page<>(pageNum, pageSize, appPage.getTotalRow());
        List<AppVO> appVOList = appService.getAppVOList(appPage.getRecords());
        appVOPage.setRecords(appVOList);
        return ResultUtils.success(appVOPage);
    }

    /**
     * 分页查询精选的应用列表（支持根据名称查询，每页最多 20 个）
     * 缓存“精选应用分页查询”的返回结果：
     * 1.value = "good_app_page"不等于存储"good_app_page"这个字符串，而是开辟一个缓存分组，分组的名字叫"good_app_page"。里面存储的是函数返回结果。
     * 2.缓存 key 由 CacheKeyUtils.generateKey(appQueryRequest) 生成，是一个哈希值
     * 3.表示只有查询前 10 页时才使用缓存，超过 10 页的查询不使用缓存，直接查询数据库。因为一般用户不会翻到10页以后的精选，这是实际情况决定的。
     * <p>
     * 例如实际上redis存的是：
     * key：good_app_page::91faab17c7774aa9ff542bbbf7bbb851
     * value：Page<AppVO>对象Java 原生序列化后的 Redis 缓存值
     * <p>
     * 经测试：
     * 不缓存的请求时间：~20ms
     * 缓存的请求时间： ~8ms
     *
     * @Cacheable的完整工作流程：
     * @EnableCaching ↓
     * 开启 Spring 缓存代理机制
     * ↓
     * 扫描 @Cacheable / @CachePut / @CacheEvict
     * ↓
     * 方法调用时进入 CacheInterceptor
     * ↓
     * 根据注解里的 value/cacheNames 找 Cache
     * ↓
     * 通过 CacheManager 获取具体缓存对象
     * ↓
     * 执行 get / put / evict
     * ↓
     * 真正读写 Redis
     */
    @Cacheable(
            value = "good_app_page",
            key = "T(com.pjh.webmaker.util.CacheKeyUtil).generateCacheKey(#appQueryRequest)",
            condition = "#appQueryRequest.pageNum <= 10"
    )
    @PostMapping("/list/page/vo/featured")
    public BaseResponse<Page<AppVO>> listFeaturedAppVOByPage(@RequestBody AppQueryRequest appQueryRequest) {
        ThrowUtils.throwIf(appQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long pageNum = appQueryRequest.getPageNum();
        long pageSize = appQueryRequest.getPageSize();
        // 限制每页最多 20 个
        if (pageSize > 20) {
            pageSize = 20;
        }
        appQueryRequest.setPageSize((int) pageSize);
        // 使用常量设置精选应用的优先级（当前以99代表精选）
        appQueryRequest.setPriority(AppConstant.GOOD_APP_PRIORITY);
        Page<App> appPage = appService.page(
                Page.of(pageNum, pageSize),
                appService.getQueryWrapper(appQueryRequest)
        );
        Page<AppVO> appVOPage = new Page<>(pageNum, pageSize, appPage.getTotalRow());
        List<AppVO> appVOList = appService.getAppVOList(appPage.getRecords());
        appVOPage.setRecords(appVOList);
        return ResultUtils.success(appVOPage);
    }


    @GetMapping("/download/{appId}")
    public void downloadAppSourceCode(@PathVariable Long appId, HttpServletRequest request, HttpServletResponse response) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用id错误！");
        User loginUser = userService.getLoginUser(request);
        // 只有应用创建者可以下载代码
        appService.validAppAuth(appId, loginUser);
        App app = appService.getById(appId);
        String codeGenType = app.getCodeGenType();
        String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/" + codeGenType + "_" + appId;
        File projectFileDir = new File(projectPath);
        ThrowUtils.throwIf(!projectFileDir.exists() || !projectFileDir.isDirectory(), ErrorCode.NOT_FOUND_ERROR, "代码目录不存在！");
        // 只使用appid作为下载文件名字，避免出现中文
        String downloadFileName = String.valueOf(appId);
        downloadService.downloadProjectAsZip(projectPath, downloadFileName, response);
    }

    //-------------------------------管理员操作start---------------------------------------------

    /**
     * 根据 id 删除任意应用
     */
    @PostMapping("/delete/admin")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteAppAdmin(@RequestBody DeleteRequest deleteRequest) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long id = deleteRequest.getId();
        App app = appService.getById(id);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR);
        boolean b = appService.removeAppWithChatHistory(id);
        return ResultUtils.success(b);
    }

    /**
     * 根据 id 更新任意应用（支持更新应用名称、应用封面、优先级）
     */
    @PostMapping("/update/admin")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateAppAdmin(@RequestBody AppUpdateAdminRequest appUpdateAdminRequest) {
        if (appUpdateAdminRequest == null || appUpdateAdminRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long id = appUpdateAdminRequest.getId();
        App existing = appService.getById(id);
        ThrowUtils.throwIf(existing == null, ErrorCode.NOT_FOUND_ERROR);
        if (StrUtil.isNotBlank(appUpdateAdminRequest.getAppName())) {
            existing.setAppName(appUpdateAdminRequest.getAppName().trim());
        }
        if (appUpdateAdminRequest.getCover() != null) {
            existing.setCover(appUpdateAdminRequest.getCover());
        }
        if (appUpdateAdminRequest.getPriority() != null) {
            existing.setPriority(appUpdateAdminRequest.getPriority());
        }
        if (appUpdateAdminRequest.getInitPrompt() != null) {
            existing.setInitPrompt(appUpdateAdminRequest.getInitPrompt());
        }
        existing.setEditTime(LocalDateTime.now());
        boolean result = appService.updateById(existing);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    /**
     * 分页查询应用列表（支持根据除时间外的任何字段查询，每页数量不限）
     */
    @PostMapping("/list/page/vo/admin")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<AppVO>> listAppVOByPageAdmin(@RequestBody AppQueryRequest appQueryRequest) {
        ThrowUtils.throwIf(appQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long pageNum = appQueryRequest.getPageNum();
        long pageSize = appQueryRequest.getPageSize();
        Page<App> appPage = appService.page(
                Page.of(pageNum, pageSize),
                appService.getQueryWrapper(appQueryRequest)
        );
        Page<AppVO> appVOPage = new Page<>(pageNum, pageSize, appPage.getTotalRow());
        List<AppVO> appVOList = appService.getAppVOList(appPage.getRecords());
        appVOPage.setRecords(appVOList);
        return ResultUtils.success(appVOPage);
    }

    /**
     * 根据 id 查看应用详情
     */
    @GetMapping("/get/admin")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<AppVO> getAppVOByIdAdmin(long id) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        App app = appService.getById(id);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(appService.getAppVO(app));
    }

    //-------------------------------管理员操作end---------------------------------------------
}
