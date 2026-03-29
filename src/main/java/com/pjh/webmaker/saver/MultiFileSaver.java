package com.pjh.webmaker.saver;

import com.pjh.webmaker.ai.MultiFileCodeResult;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;

import java.io.File;

public class MultiFileSaver implements CodeSaver<MultiFileCodeResult>{
    @Override
    public File saveCode(MultiFileCodeResult multiFileCodeResult,Long appId) {
        String baseDirPath = CodeSaver.buildUniqueDir(CodeGenTypeEnum.MULTI_FILE.getValue(),appId);
        CodeSaver.writeToFile(baseDirPath, "index.html", multiFileCodeResult.getHtmlCode());
        CodeSaver.writeToFile(baseDirPath, "style.css", multiFileCodeResult.getCssCode());
        CodeSaver.writeToFile(baseDirPath, "script.js", multiFileCodeResult.getJsCode());
        return new File(baseDirPath);
    }
}
