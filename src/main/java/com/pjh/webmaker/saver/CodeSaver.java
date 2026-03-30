package com.pjh.webmaker.saver;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;

public interface CodeSaver<T> {

    // 文件保存根目录
    // System.getProperty("user.dir") 是 Java 提供的系统属性获取方法，返回当前 Java 程序的工作目录，即web-maker
    static final String FILE_SAVE_ROOT_DIR = AppConstant.CODE_OUTPUT_ROOT_DIR;

    File saveCode(T t, Long appId);

    /**
     * 写入单个文件
     */
    static void writeToFile(String dirPath, String filename, String content) {
        String filePath = dirPath + File.separator + filename;
        FileUtil.writeString(content, filePath, StandardCharsets.UTF_8);
    }

    /**
     * 构建唯一目录路径：tmp/code_output/bizType_雪花ID
     */
    static String buildUniqueDir(String bizType, Long appId) {
        ThrowUtils.throwIf(appId == null, ErrorCode.NOT_FOUND_ERROR, "应用ID不能为空");

        String uniqueDirName = StrUtil.format("{}_{}", bizType, appId);
        String dirPath = FILE_SAVE_ROOT_DIR + File.separator + uniqueDirName;
        FileUtil.mkdir(dirPath);
        return dirPath;
    }
}
