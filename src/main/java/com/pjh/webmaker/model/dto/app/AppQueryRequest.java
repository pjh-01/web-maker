package com.pjh.webmaker.model.dto.app;

import com.pjh.webmaker.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.io.Serial;

/**
 * 应用查询请求（涉及到可能会被用作分页查询的字段）
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AppQueryRequest extends PageRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用封面
     */
    private String cover;


    /**
     * 代码生成类型
     */
    private String codeGenType;


    /**
     * 部署标识
     */
    private String deployKey;

    /**
     * 优先级
     */
    private Integer priority;

    /**
     * 创建用户id
     */
    private Long userId;

    @Serial
    private static final long serialVersionUID = 1L;
}
