package com.pjh.webmaker.core.builder;

import cn.hutool.core.util.RuntimeUtil;
import cn.hutool.core.util.StrUtil;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.exception.ThrowUtils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 命令执行工具
 */
public class CommandExecutor {

    /**
     * 在指定目录执行命令
     *
     * @param workDirPath   工作目录
     * @param command       待执行命令
     * @param timeoutMillis 超时时间（毫秒）
     * @return 命令执行结果
     */
    public static ExecuteCommandResult executeCommand(String workDirPath, String command, long timeoutMillis) {
        ThrowUtils.throwIf(StrUtil.isBlank(workDirPath), ErrorCode.PARAMS_ERROR, "工作目录不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(command), ErrorCode.PARAMS_ERROR, "待执行命令不能为空");
        ThrowUtils.throwIf(timeoutMillis <= 0, ErrorCode.PARAMS_ERROR, "超时时间必须大于 0");

        File workDir = new File(workDirPath);
        ThrowUtils.throwIf(!workDir.exists(), ErrorCode.NOT_FOUND_ERROR, "工作目录不存在");
        ThrowUtils.throwIf(!workDir.isDirectory(), ErrorCode.PARAMS_ERROR, "工作目录不是文件夹");

        Process process = RuntimeUtil.exec(null, workDir, buildShellCommand(command));
        CompletableFuture<String> outputFuture = CompletableFuture.supplyAsync(() ->
                RuntimeUtil.getResult(process, StandardCharsets.UTF_8));
        CompletableFuture<String> errorFuture = CompletableFuture.supplyAsync(() ->
                RuntimeUtil.getErrorResult(process, StandardCharsets.UTF_8));

        try {
            boolean finished = process.waitFor(timeoutMillis, TimeUnit.MILLISECONDS);
            if (!finished) {
                RuntimeUtil.destroy(process);
                return new ExecuteCommandResult(null, getNow(outputFuture), getNow(errorFuture), true);
            }
            return new ExecuteCommandResult(process.exitValue(), outputFuture.join(), errorFuture.join(), false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            RuntimeUtil.destroy(process);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "命令执行被中断");
        }
    }

    private static String[] buildShellCommand(String command) {
        String osName = System.getProperty("os.name").toLowerCase();
        if (osName.contains("win")) {
            return new String[]{"cmd", "/c", command};
        }
        return new String[]{"sh", "-c", command};
    }

    private static String getNow(CompletableFuture<String> future) {
        return future.isDone() ? future.getNow("") : "";
    }

    public record ExecuteCommandResult(Integer exitCode, String output, String errorOutput, boolean timeout) {
    }
}
