package com.pjh.webmaker.saver;

import com.pjh.webmaker.ai.HtmlCodeResult;
import com.pjh.webmaker.model.enums.CodeGenTypeEnum;
import java.io.File;

public class HtmlSaver implements CodeSaver <HtmlCodeResult>{


    @Override
    public File saveCode(HtmlCodeResult htmlCodeResult,Long appId) {
        String baseDirPath = CodeSaver.buildUniqueDir(CodeGenTypeEnum.HTML.getValue(),appId);
        CodeSaver.writeToFile(baseDirPath, "index.html", htmlCodeResult.getHtmlCode());
        return new File(baseDirPath);
    }


}
