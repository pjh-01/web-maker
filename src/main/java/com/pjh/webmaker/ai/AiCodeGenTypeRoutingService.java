package com.pjh.webmaker.ai;

import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import dev.langchain4j.service.SystemMessage;

/**
 * 智能路由——使用大模型智能选择合适的生成模式（html，multi_file,vue_project）
 */
public interface AiCodeGenTypeRoutingService {

    @SystemMessage(fromResource = "prompt/codegen-routing-type-system-prompt.txt")
    CodeGenTypeEnum selectCodeGenTypeEnum(String userMessage);
}
