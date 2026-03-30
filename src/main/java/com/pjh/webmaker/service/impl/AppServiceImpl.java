package com.pjh.webmaker.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.pjh.webmaker.ai.AiCodeGeneratorService;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.core.AiCodeGeneratorFacade;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;
import com.pjh.webmaker.model.dto.app.AppQueryRequest;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.mapper.AppMapper;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import com.pjh.webmaker.model.vo.AppVO;
import com.pjh.webmaker.model.vo.UserVO;
import com.pjh.webmaker.service.AppService;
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
 * 应用 服务层实现。
 *
 * @author <a href="https://mybatis-flex.com/">庞嘉豪</a>
 */
@Service
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @Autowired
    private UserService userService;

    @Autowired
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        // 这里可以添加一些脱敏或额外处理
        BeanUtils.copyProperties(app, appVO);
        // 把创建用户的信息也加进去
        Long userId = app.getUserId();
        User user = userService.getById(userId);
        UserVO userVO = userService.getUserVO(user);
        appVO.setUser(userVO);
        return appVO;
    }


    /**
     * 服务分页查询
     *
     * @param appList
     * @return
     */
    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        // appVO中还需要封装userVO，批量获取用户id
        // 为什么用set？因为后面还有根据appList中的userId匹配对应的userVO
        // set可以创建map，天然把userId和userVO一对一匹配，加速后续插入到appVOList中
        // 因为我本来写的是list，发现后面还需要遍历搜索，效率低
        Set<Long> userIdList = appList.stream()
                .map(App::getUserId)
                .collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userService.listByIds(userIdList).stream()
                .map(user -> userService.getUserVO(user))
                .collect(Collectors.toMap(UserVO::getId, userVO -> userVO));
        //把userVO对应userId插入appVOList中
        List<AppVO> appVOList = appList.stream().map(
                app -> {
                    AppVO appVO = this.getAppVO(app);
                    appVO.setUser(userVOMap.get(app.getUserId()));
                    return appVO;
                }
        ).collect(Collectors.toList());
        return appVOList;
    }

    @Override
    public Boolean validAppAuth(Long appId, User loginUser) {
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "appId参数错误");
        }
        App app = this.getById(appId);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "该app不存在！");
        }
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "非本人app，无权限操作！");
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
        // 1. 校验参数
        if (appId == null || appId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "appId参数错误");
        }
        if (StrUtil.isBlank(userMessage)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户消息不能为空");
        }
        // 2. 校验应用是否属于当前用户(validAppAuth已包含app判空的逻辑)
        this.validAppAuth(appId, loginUser);
        // 3. 获取应用信息
        App app = this.getById(appId);
        if (app == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "该app不存在！");
        }
        // 4. 调用 OpenAI 接口
        String codeGenType = app.getCodeGenType();
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        return aiCodeGeneratorFacade.generateAndSaveCodeStream(userMessage, codeGenTypeEnum, appId);
    }

    @Override
    public String deployAPP(Long appId, User loginUser) {
        this.validAppAuth(appId, loginUser);
        App app = this.getById(appId);
        String deployKey = app.getDeployKey();
        App updateAPP = new App();
        if (StrUtil.isBlank(deployKey)) {
            deployKey = RandomUtil.randomString(6);// 6位字母+数字
        }
        // 构建部署文件路径(原output路径)
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
        // 检查路径是否有效
        File outputFile = new File(sourceDirPath);
        ThrowUtils.throwIf(!outputFile.exists(), ErrorCode.NOT_FOUND_ERROR, "部署文件不存在,请先生成应用！");
        // 复制output文件到deploy目录
        String deployDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
        File deployFile = new File(deployDirPath);
        try {
            FileUtil.copyContent(outputFile, deployFile, true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "部署失败，文件操作异常！");
        }
        // 更新app信息
        updateAPP.setId(appId);
        updateAPP.setDeployKey(deployKey);
        updateAPP.setDeployedTime(LocalDateTime.now());
        boolean result = this.updateById(updateAPP);
        ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR, "更新APP信息失败！");
        return AppConstant.CODE_DEPLOY_HOST + "/" + deployKey +"/";

    }
}
