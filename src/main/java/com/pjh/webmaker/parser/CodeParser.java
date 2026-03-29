package com.pjh.webmaker.parser;

/**
 * 代码解析器策略接口
 */
public interface CodeParser<T>{

    /**
     * 提供泛型，根据单文件还是多文件让子类具体实现对应的解析流程
     * @param content LLM返回的文本结果
     * @return 解析后的结果
     */
    T parseCode(String content);
}
