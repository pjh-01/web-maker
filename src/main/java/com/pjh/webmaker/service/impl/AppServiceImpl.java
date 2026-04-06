package com.pjh.webmaker.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.core.AiCodeGeneratorFacade;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.mapper.AppMapper;
import com.pjh.webmaker.model.dto.app.AppQueryRequest;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.model.vo.AppVO;
import com.pjh.webmaker.model.vo.UserVO;
import com.pjh.webmaker.service.AppService;
import com.pjh.webmaker.service.ChatHistoryService;
import com.pjh.webmaker.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现
 */
@Service
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @Autowired
    private UserService userService;

    @Autowired
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Autowired
    private ChatHistoryService chatHistoryService;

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
        String codeGenType = app.getCodeGenType();
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        StringBuilder aiReplyBuilder = new StringBuilder();
        return aiCodeGeneratorFacade.generateAndSaveCodeStream(userMessage, codeGenTypeEnum, appId)
                .doOnNext(aiReplyBuilder::append)
                .doOnComplete(() -> {
                    String aiMessage = aiReplyBuilder.toString();
                    if (StrUtil.isNotBlank(aiMessage)) {
                        boolean saveAiMessageResult = chatHistoryService.saveAiMessage(appId, loginUser, aiMessage);
                        ThrowUtils.throwIf(!saveAiMessageResult, ErrorCode.OPERATION_ERROR, "保存 AI 消息失败");
                    }
                })
                .doOnError(e -> {
                    String partialReply = aiReplyBuilder.toString();
                    String errorMessage = "AI 回复失败：" + e.getMessage();
                    if (StrUtil.isNotBlank(partialReply)) {
                        errorMessage += "\n部分回复内容：\n" + partialReply;
                    }
                    boolean saveErrorMessageResult = chatHistoryService.saveAiErrorMessage(appId, loginUser, errorMessage);
                    ThrowUtils.throwIf(!saveErrorMessageResult, ErrorCode.OPERATION_ERROR, "保存 AI 错误消息失败");
                });
    }

    @Override
    public String deployAPP(Long appId, User loginUser) {
        this.validAppAuth(appId, loginUser);
        App app = this.getById(appId);
        String deployKey = app.getDeployKey();
        App updateAPP = new App();
        if (StrUtil.isBlank(deployKey)) {
            deployKey = RandomUtil.randomString(6);
        }
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
        File outputFile = new File(sourceDirPath);
        ThrowUtils.throwIf(!outputFile.exists(), ErrorCode.NOT_FOUND_ERROR, "部署文件不存在，请先生成应用");
        String deployDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
        File deployFile = new File(deployDirPath);
        try {
            FileUtil.copyContent(outputFile, deployFile, true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "部署失败，文件操作异常");
        }
        updateAPP.setId(appId);
        updateAPP.setDeployKey(deployKey);
        updateAPP.setDeployedTime(LocalDateTime.now());
        boolean result = this.updateById(updateAPP);
        ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR, "更新 APP 信息失败");
        return AppConstant.CODE_DEPLOY_HOST + "/" + deployKey + "/";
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
