package com.pjh.webmaker.parser;

import com.pjh.webmaker.model.enums.CodeGenTypeEnum;

public class CodeParserExecutor {

    private static final HtmlParser htmlParser = new HtmlParser();

    private static final MultiFileParser multiFileParser = new MultiFileParser();


    /**
     * 执行代码解析，是整个parser包对外(对AiCodeGeneratorFacade)提供的唯一接口
     * @param codeContent LLM结果内容
     * @param codeGenTypeEnum 进行代码解析的枚举类型
     * @return 对应的解析结果
     */
    public static Object executeParser(String codeContent, CodeGenTypeEnum codeGenTypeEnum) {
        return switch (codeGenTypeEnum) {
            // case HTML:return xx这种写法是错误的，除非使用yield代替return，这是规定
            // 需要使用 -> 来指定返回值
            case HTML -> htmlParser.parseCode(codeContent);
            case MULTI_FILE -> multiFileParser.parseCode(codeContent);
            case VUE_PROJECT -> multiFileParser.parseCode(codeContent);
        };
    }
}
