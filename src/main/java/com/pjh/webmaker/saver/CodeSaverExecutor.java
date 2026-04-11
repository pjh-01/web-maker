package com.pjh.webmaker.saver;

import com.pjh.webmaker.ai.HtmlCodeResult;
import com.pjh.webmaker.ai.MultiFileCodeResult;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;

import java.io.File;

public class CodeSaverExecutor {

    public static final HtmlSaver htmlSaver = new HtmlSaver();

    public static  final MultiFileSaver multiFileSaver = new MultiFileSaver();

    /**
     * 执行代码保存，是整个saver包对外(对AiCodeGeneratorFacade)提供的唯一接口
     * @param codeResult 解析结果
     * @param codeGenTypeEnum 进行代码解析的枚举类型
     * @return 保存的目录
     */
    public static File executeSaver(Object codeResult, CodeGenTypeEnum codeGenTypeEnum,Long appId) {
        return switch (codeGenTypeEnum){
            case HTML -> htmlSaver.saveCode((HtmlCodeResult) codeResult,appId);
            case MULTI_FILE -> multiFileSaver.saveCode((MultiFileCodeResult) codeResult,appId);
            case VUE_PROJECT -> multiFileSaver.saveCode((MultiFileCodeResult) codeResult,appId);
        };
    }
}
