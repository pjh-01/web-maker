package com.pjh.webmaker.aop;

import com.pjh.webmaker.annotation.AuthCheck;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.model.entity.User;
import com.pjh.webmaker.model.enums.UserRoleEnum;
import com.pjh.webmaker.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;


/**
 * 表示这个类是一个 切面类。
 * AOP 可以理解为：在不修改原方法代码的情况下，在方法执行前、执行后或执行过程中插入额外逻辑。
 */
@Aspect
@Component
public class AuthInterceptor {

    @Resource
    private UserService userService;

    /**
     * 执行拦截
     *
     * 1.@Around属于 环绕通知，可以控制目标方法是否执行、何时执行、执行后如何处理返回值。
     *
     * 2.ProceedingJoinPoint 是 JoinPoint 的增强版，专门用于 @Around。
     *
     * 它除了可以获取方法参数、签名、目标对象以外，还可以调用：joinPoint.proceed();
     *
     * 也就是手动执行目标方法。
     *
     * @param joinPoint 切入点
     * @param authCheck 权限校验注解
     *
     * 使用方法：@AuthCheck(mustRole = UserConstant.ADMIN_ROLE)表示该方法需要管理员权限
     */
    @Around("@annotation(authCheck)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        String mustRole = authCheck.mustRole();
        RequestAttributes requestAttributes = RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();
        // 当前登录用户
        User loginUser = userService.getLoginUser(request);
        UserRoleEnum mustRoleEnum = UserRoleEnum.getEnumByValue(mustRole);
        // 不需要权限，放行
        if (mustRoleEnum == null) {
            return joinPoint.proceed();
        }
        // 以下为：必须有该权限才通过
        // 获取当前用户具有的权限
        UserRoleEnum userRoleEnum = UserRoleEnum.getEnumByValue(loginUser.getUserRole());
        // 没有权限，拒绝
        if (userRoleEnum == null) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 要求必须有管理员权限，但用户没有管理员权限，拒绝
        if (UserRoleEnum.ADMIN.equals(mustRoleEnum) && !UserRoleEnum.ADMIN.equals(userRoleEnum)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        // 通过权限校验，放行
        return joinPoint.proceed();
    }
}
