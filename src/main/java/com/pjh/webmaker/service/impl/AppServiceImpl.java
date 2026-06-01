package com.pjh.webmaker.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.pjh.webmaker.ai.AiCodeGenTypeRoutingService;
import com.pjh.webmaker.ai.AiCodeGenTypeRoutingServiceFactory;
import com.pjh.webmaker.ai.AiCodeGeneratorServiceFactory;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.core.AiCodeGeneratorFacade;
import com.pjh.webmaker.core.handler.StreamHandlerExecutor;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.mapper.AppMapper;
import com.pjh.webmaker.model.dto.app.AppAddRequest;
import com.pjh.webmaker.model.dto.app.AppQueryRequest;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.model.vo.AppVO;
import com.pjh.webmaker.model.vo.UserVO;
import com.pjh.webmaker.monitor.MonitorContext;
import com.pjh.webmaker.monitor.MonitorContextHolder;
import com.pjh.webmaker.service.AppService;
import com.pjh.webmaker.service.ChatHistoryService;
import com.pjh.webmaker.service.UserService;
import com.pjh.webmaker.util.WebScreenshotUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现
 */
@Slf4j
@Service
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @Autowired
    private UserService userService;

    @Autowired
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Autowired
    private ChatHistoryService chatHistoryService;

    @Resource
    private StreamHandlerExecutor streamHandlerExecutor;

    @Resource
    private AiCodeGenTypeRoutingServiceFactory aiCodeGenTypeRoutingServiceFactory;

    @Value("${webmaker.deploy.host:http://localhost}")
    private String codeDeployHost;

    @Value("${webmaker.deploy.root-dir:${user.dir}/src/main/resources/static/code_deploy}")
    private String codeDeployRootDir;

    @Override
    public Long createApp(AppAddRequest appAddRequest,User loginUser) {
        ThrowUtils.throwIf(appAddRequest == null, ErrorCode.PARAMS_ERROR);
        // 参数校验
        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(initPrompt == null, ErrorCode.PARAMS_ERROR, "初始化prompt不能为空！");
        App app = new App();
        BeanUtil.copyProperties(appAddRequest, app);
        // 默认应用名称为初始化 prompt 的前 10 个字符
        app.setAppName(initPrompt.substring(0, Math.min(10, initPrompt.length())));
        app.setUserId(loginUser.getId());
        // 让大模型根据需求的复杂度生成合适的CodeGenTypeEnum类型，其实有点不准
        AiCodeGenTypeRoutingService routingService = aiCodeGenTypeRoutingServiceFactory.createAiCodeGenTypeEnumService();
        CodeGenTypeEnum codeGenTypeEnum = routingService.selectCodeGenTypeEnum(initPrompt);
        app.setCodeGenType(codeGenTypeEnum.getValue());
        boolean result = this.save(app);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return app.getId();
    }

    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        BeanUtils.copyProperties(app, appVO);
        Long userId = app.getUserId();
        User user = userService.getById(userId);
        UserVO userVO = userService.getUserVO(user);
        appVO.setUser(userVO);
        return appVO;
    }

    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        Set<Long> userIdList = appList.stream()
                .map(App::getUserId)
                .collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userService.listByIds(userIdList).stream()
                .map(userService::getUserVO)
                .collect(Collectors.toMap(UserVO::getId, userVO -> userVO));
        return appList.stream().map(app -> {
            AppVO appVO = this.getAppVO(app);
            appVO.setUser(userVOMap.get(app.getUserId()));
            return appVO;
        }).collect(Collectors.toList());
    }

    @Override
    public Boolean validAppAuth(Long appId, User loginUser) {
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "appId参数错误");
        }
        App app = this.getById(appId);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        }
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "非本人应用，无权限操作");
        }
        return true;
    }

    @Override
    public QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = appQueryRequest.getId();
        String appName = appQueryRequest.getAppName();
        String cover = appQueryRequest.getCover();
        String codeGenType = appQueryRequest.getCodeGenType();
        Integer priority = appQueryRequest.getPriority();
        Long userId = appQueryRequest.getUserId();
        String sortField = appQueryRequest.getSortField();
        String sortOrder = appQueryRequest.getSortOrder();
        return QueryWrapper.create()
                .eq("id", id)
                .eq("codeGenType", codeGenType)
                .eq("priority", priority)
                .eq("userId", userId)
                .like("appName", appName)
                .like("cover", cover)
                .orderBy(sortField, "ascend".equals(sortOrder));
    }

    @Override
    public Flux<String> chatToGenCode(String userMessage, Long appId, User loginUser) {
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "appId参数错误");
        }
        if (StrUtil.isBlank(userMessage)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户消息不能为空");
        }
        this.validAppAuth(appId, loginUser);
        App app = this.getById(appId);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        }
        boolean saveUserMessageResult = chatHistoryService.saveUserMessage(appId, loginUser, userMessage);
        ThrowUtils.throwIf(!saveUserMessageResult, ErrorCode.OPERATION_ERROR, "保存用户消息失败");
        // 添加性能监控，设置监控上下文
        String codeGenType = app.getCodeGenType();
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        // 调用LLM进行对话
        return Flux.defer(() -> {
            MonitorContextHolder.setContext(MonitorContext.builder()
                    .userId(String.valueOf(loginUser.getId()))
                    .appId(String.valueOf(appId))
                    .build());
            Flux<String> originalFlux = aiCodeGeneratorFacade.generateAndSaveCodeStream(userMessage, codeGenTypeEnum, appId);
            assert codeGenTypeEnum != null;
            return streamHandlerExecutor.execute(originalFlux, appId, loginUser, codeGenTypeEnum)
                    .doFinally(signalType -> MonitorContextHolder.clearContext());
                    // 无论正常完成还是异常结束，都清理监控上下文，避免内存泄漏
        });
    }

    @Override
    public String deployAPP(Long appId, User loginUser) {
        this.validAppAuth(appId, loginUser);
        App app = this.getById(appId);
        String rawDeployKey = app.getDeployKey();
        // 新线程只能访问final或effectively final的变量，所以deployKey必须是final的。
        // 虽然app对象的deployKey字段是可以修改的，但它不是一个变量，不能被线程访问，所以需要把它赋值给一个新的final变量。
        final String deployKey = StrUtil.isBlank(rawDeployKey)
                ? RandomUtil.randomString(6)
                : rawDeployKey;
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
        File outputFile = new File(sourceDirPath);
        ThrowUtils.throwIf(!outputFile.exists(), ErrorCode.NOT_FOUND_ERROR, "部署文件不存在，请先生成应用");
        String deployDirPath = codeDeployRootDir + File.separator + deployKey;
        File deployFile = new File(deployDirPath);
        try {
            // 如果是vue项目，只需要移动dist目录即可
            if (StrUtil.equals(codeGenType, CodeGenTypeEnum.VUE_PROJECT.getValue())) {
                File distFile = new File(sourceDirPath, "dist");
                ThrowUtils.throwIf(!distFile.exists(), ErrorCode.NOT_FOUND_ERROR, "dist目录不存在！");
                outputFile = distFile;
            }
            FileUtil.copyContent(outputFile, deployFile, true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "部署失败，文件操作异常");
        }

        // 匿名线程异步执行截图，更新app操作。因为截图比较耗时
        Thread.startVirtualThread(() -> {
            try {
                String imagePath = WebScreenshotUtils.saveWebPageScreenshot(buildDeployUrl(deployKey));
                App updateApp = new App();
                updateApp.setId(appId);
                updateApp.setDeployKey(deployKey);
                updateApp.setCover(imagePath);
                updateApp.setDeployedTime(LocalDateTime.now());
                boolean result = this.updateById(updateApp);
                if (!result) {
                    // 一定要用日志管理，不能抛出异常。因为即使线程抛出异常，也不会让外面的主线程失败，等于没用
                    log.error("更新 APP 信息失败, appId={}", appId);
                }
            } catch (Exception e) {
                log.error("异步更新 APP 信息失败, appId={}", appId, e);
            }
        });
        return buildDeployUrl(deployKey);
    }

    private String buildDeployUrl(String deployKey) {
        return codeDeployHost.replaceAll("/+$", "") + "/" + deployKey + "/";
    }

    @Override
    public boolean removeAppWithChatHistory(Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 id 错误");
        App app = this.getById(appId);
        if (app == null) {
            return false;
        }
        chatHistoryService.removeByAppId(appId);
        return this.removeById(appId);
    }
}
