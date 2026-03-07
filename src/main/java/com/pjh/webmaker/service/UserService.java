package com.pjh.webmaker.service;

import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.pjh.webmaker.model.dto.user.UserQueryRequest;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.vo.LoginUserVO;
import com.pjh.webmaker.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 * 用户 服务层。
 *
 * @author <a href="https://mybatis-flex.com/">庞嘉豪</a>
 */
public interface UserService extends IService<User> {
    /**
     * 盐值混淆加密
     * @param userPassword 用户密码
     * @return 无返回
     */
    String getEncryptPassword(String userPassword);

    /**
     * 用户注册
     *
     * @param userAccount   用户账户
     * @param userPassword  用户密码
     * @param checkPassword 校验密码
     * @return 新用户 id
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);


    /**
     * 用户登录
     *
     * @param userAccount  用户账户
     * @param userPassword 用户密码
     * @param request
     * @return 脱敏后的用户信息
     */
    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);


    /**
     * 获取脱敏的已登录用户信息
     *
     * @return 脱敏后的用户信息
     */
    LoginUserVO getLoginUserVO(User user);

    /**
     * 获取当前登录用户
     *
     * @param request
     * @return
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 用户注销
     *
     * @param request
     * @return
     */
    boolean userLogout(HttpServletRequest request);


    /**
     * 供管理员使用的获取用户信息（脱敏）
     * @param user
     * @return
     */
    UserVO getUserVO(User user);

    /**
     * 供管理员使用的获取批量用户信息（脱敏）
     * @param userList
     * @return
     */
    List<UserVO> getUserVOList(List<User> userList);


    /**
     * 将dto中的用户查询请求包装为QueryWrapper
     * 精确匹配：id、userRole（使用 eq 方法）；
     * 模糊匹配：userAccount、userName、userProfile（使用 like 方法）；
     * 排序规则：根据 sortField 字段排序，sortOrder 为 "ascend" 时升序，否则默认降序（MyBatis-Plus 特性）
     * @param userQueryRequest
     * @return
     */
    QueryWrapper getQueryWrapper(UserQueryRequest userQueryRequest);
}
