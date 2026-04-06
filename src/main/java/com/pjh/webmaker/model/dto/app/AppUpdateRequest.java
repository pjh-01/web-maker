package com.pjh.webmaker.model.dto.app;

import lombok.Data;

import java.io.Serializable;

/**
 * 应用更新请求（用户）
 */
@Data
public class AppUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用封面（图片链接）
     */
    private String cover;

    /**
     * 初始提示词
     */
    private String initPrompt;

    private static final long serialVersionUID = 1L;
}
