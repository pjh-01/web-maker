package com.pjh.webmaker.core.builder;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;

@Slf4j
@Component
public class VueProjectBuilder {

    private static final long NPM_INSTALL_TIMEOUT = 5 * 60 * 1000L;

    private static final long NPM_BUILD_TIMEOUT = 3 * 60 * 1000L;

    private CommandExecutor.ExecuteCommandResult executeNpmInstall(String workDir) {
        log.info("正在执行 npm install...");
        String cmd = "npm install";
        return CommandExecutor.executeCommand(workDir, cmd, NPM_INSTALL_TIMEOUT);
    }

    private CommandExecutor.ExecuteCommandResult executeNpmBuild(String workDir) {
        log.info("正在执行 npm run build...");
        String cmd = "npm run build";
        return CommandExecutor.executeCommand(workDir, cmd, NPM_BUILD_TIMEOUT);
    }


    /**
     * 异步构建vue项目，不阻塞主线程
     * @param vueProjectPath
     */
    public void buildVueProjectAsync(String vueProjectPath) {
        Thread.ofVirtual().name("Vue-Builder-" + System.currentTimeMillis()).start(() -> {
            try {
                File vueProjectDir = new File(vueProjectPath);
                if (!vueProjectDir.exists() || !vueProjectDir.isDirectory()) {
                    log.error("Vue 项目目录不存在或不是文件夹，路径：{}", vueProjectPath);
                    return;
                }

                File packageFile = new File(vueProjectDir, "package.json");
                if (!packageFile.exists() || !packageFile.isFile()) {
                    log.error("package.json 文件不存在，路径：{}", packageFile.getAbsolutePath());
                    return;
                }

                log.info("开始构建 Vue 项目，路径：{}", vueProjectPath);
                CommandExecutor.ExecuteCommandResult installResult = executeNpmInstall(vueProjectPath);
                if (isCommandFailed(installResult)) {
                    log.error("npm install 执行失败，路径：{}，exitCode：{}，timeout：{}，error：{}",
                            vueProjectPath, installResult.exitCode(), installResult.timeout(), installResult.errorOutput());
                    return;
                }
                log.info("npm install 执行成功，路径：{}", vueProjectPath);

                CommandExecutor.ExecuteCommandResult buildResult = executeNpmBuild(vueProjectPath);
                if (isCommandFailed(buildResult)) {
                    log.error("npm run build 执行失败，路径：{}，exitCode：{}，timeout：{}，error：{}",
                            vueProjectPath, buildResult.exitCode(), buildResult.timeout(), buildResult.errorOutput());
                    return;
                }

                log.info("Vue 项目构建完成，路径：{}", vueProjectPath);
            } catch (Exception e) {
                log.error("Vue 项目构建被中断，路径：{}", vueProjectPath, e);
            }
        });
    }

    private boolean isCommandFailed(CommandExecutor.ExecuteCommandResult result) {
        return result == null || result.timeout() || result.exitCode() == null || result.exitCode() != 0;
    }
}
