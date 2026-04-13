package com.pjh.webmaker.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.pjh.webmaker.model.dto.app.AppAddRequest;
import com.pjh.webmaker.model.dto.app.AppQueryRequest;
import com.pjh.webmaker.model.entity.App;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.vo.AppVO;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 应用 服务层。
 *
 * @author <a href="https://mybatis-flex.com/">庞嘉豪</a>
 */
public interface AppService extends IService<App> {

    /**
     * 创建应用
     * @param appAddRequest
     * @return
     */
    Long createApp(AppAddRequest appAddRequest,User loginUser);

    /**
     * 获取应用视图对象
     * @param app
     * @return
     */
    AppVO getAppVO(App app);

    /**
     * 获取应用视图对象列表
     * @param appList
     * @return
     */
    List<AppVO> getAppVOList(List<App> appList);

    /**
     * 校验应用是否属于当前用户
     * @param appId
     * @param loginUser
     */
    Boolean validAppAuth(Long appId, User loginUser);

    /**
     * 获取应用分页查询条件
     * @param appQueryRequest
     * @return
     */
    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);


    /**
     * 与前端进行对话，生成代码
     * @param userMessage
     * @param appId
     * @param loginUser
     * @return
     */
    Flux<String> chatToGenCode(String userMessage, Long appId,User loginUser);


    /**
     * 部署应用，返回部署结果（比如访问链接）
     * @param appId
     * @param loginUser
     * @return
     */
    String deployAPP(Long appId, User loginUser);

    boolean removeAppWithChatHistory(Long appId);
}
