package com.pjh.webmaker.ai.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.RuntimeUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.system.SystemUtil;
import com.pjh.webmaker.ai.tools.BaseTool;
import com.pjh.webmaker.constant.AppConstant;
import com.pjh.webmaker.exception.BusinessException;
import com.pjh.webmaker.exception.ErrorCode;
import com.pjh.webmaker.model.entity.ImageResource;
import com.pjh.webmaker.model.enums.ImageCategoryEnum;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 生成架构图工具:将mermaid代码转换为图片
 */
@Slf4j
@Component
public class MermaidDiagramTool extends BaseTool {

    @Override
    public String getToolName() {
        return "generateMermaidDiagram";
    }

    @Override
    public String getDisplayName() {
        return "生成架构图";
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String relativeFilePath = arguments.getStr("query");
        return String.format("[工具调用] %s %s", getDisplayName(), relativeFilePath);
    }

    @Tool("将 Mermaid 代码转换为架构图图片，用于展示系统结构和技术关系")
    public List<ImageResource> generateMermaidDiagram(@P("Mermaid 图表代码") String mermaidCode,
                                                      @P("架构图描述") String description) {
        if (StrUtil.isBlank(mermaidCode)) {
            return new ArrayList<>();
        }
        try {
            // 直接转换并保存到本地目录
            File diagramFile = convertMermaidToSvg(mermaidCode);

            return Collections.singletonList(ImageResource.builder()
                    .category(ImageCategoryEnum.ARCHITECTURE)
                    .description(description)
                    // 这里返回本地文件绝对路径；如果你后续有静态资源映射，再改成可访问URL
                    .url(diagramFile.getAbsolutePath())
                    .build());
        } catch (Exception e) {
            log.error("生成架构图失败: {}", e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    /**
     * 将 Mermaid 代码转换为 SVG 图片，并保存到本地目录
     */
    private File convertMermaidToSvg(String mermaidCode) {
        File tempInputFile = null;
        try {
            // 1. 创建临时输入文件
            tempInputFile = FileUtil.createTempFile("mermaid_input_", ".mmd", true);
            FileUtil.writeUtf8String(mermaidCode, tempInputFile);

            // 2. 确保目标目录存在
            File outputDir = FileUtil.mkdir(AppConstant.Mermaid_Diagram_ROOT_DIR);

            // 3. 在目标目录中生成唯一文件名
            String fileName = String.format("mermaid_%s.svg", RandomUtil.randomString(12));
            File outputFile = new File(outputDir, fileName);

            // 4. 根据操作系统选择命令
            String command = SystemUtil.getOsInfo().isWindows() ? "mmdc.cmd" : "mmdc";

            // 5. 构建命令
            String cmdLine = String.format("%s -i %s -o %s -b transparent",
                    command,
                    tempInputFile.getAbsolutePath(),
                    outputFile.getAbsolutePath()
            );

            // 6. 执行命令
            String execResult = RuntimeUtil.execForStr(cmdLine);
            log.info("Mermaid CLI 执行结果: {}", execResult);

            // 7. 检查输出文件
            if (!outputFile.exists() || outputFile.length() == 0) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "Mermaid CLI 执行失败");
            }

            return outputFile;
        } finally {
            // 只清理临时输入文件，输出文件保留在本地目录
            if (tempInputFile != null) {
                FileUtil.del(tempInputFile);
            }
        }
    }
}


