package com.pjh.webmaker.constant;

public interface AppConstant {

    /**
     * 约定精选应用的优先级为99
     */
    Integer GOOD_APP_PRIORITY = 99;


    /**
     * 约定默认应用的优先级为0
     */
    Integer DEFAULT_APP_PRIORITY = 0;

    /**
     * 应用生成目录
     */
    String CODE_OUTPUT_ROOT_DIR = System.getProperty("user.dir") + "/src/main/resources/static/code_output";

    /**
     * 应用部署目录
     */
    String CODE_DEPLOY_ROOT_DIR = System.getProperty("user.dir") + "/src/main/resources/static/code_deploy";

    /**
     * 应用封面截图目录
     */
    String SCREEN_SHOT_ROOT_DIR = System.getProperty("user.dir") + "/src/main/resources/static/screen_shot";

    /**
     * 应用封面截图目录
     */
    String Mermaid_Diagram_ROOT_DIR = System.getProperty("user.dir") + "/src/main/resources/static/mermaid_diagram";

    /**
     * 应用部署域名
     */
    String CODE_DEPLOY_HOST = "http://localhost";

}
