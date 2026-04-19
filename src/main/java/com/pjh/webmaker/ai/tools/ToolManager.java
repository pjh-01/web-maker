package com.pjh.webmaker.ai.tools;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 工具管理器
 * 统一管理所有工具，提供根据名称获取工具的功能
 *
 * 整个ToolManager的执行顺序：
 * 1.Spring 创建 ToolManager 对象
 * 2.Spring 把 tools 数组注入进来
 * 3.Spring 自动调用 initTools()
 */
@Slf4j
@Component
public class ToolManager {

    /**
     * 工具名称到工具实例的映射
     */
    private final Map<String, BaseTool> toolMap = new HashMap<>();

    /**
     * 自动注入所有工具
     *
     * 让 Spring 把符合条件的对象自动塞进这个字段里。
     *
     * 在你这个场景里，它的意思可以理解成：
     *
     * 把容器中所有属于 BaseTool 类型的工具 Bean，注入到 tools 数组里。所以tools本身里面就有所有的tool实例了！
     * 这也是为什么需要在基础tool上面加@Component注解的原因，这样Spring才能把它们识别为Bean并进行注入。
     *
     * tips：langchain的tools能力需要接收数组，而不是list集合，这是规定
     */
    @Resource
    private BaseTool[] tools;

    /**
     * 初始化工具映射
     * @PostConstruct  注解的意思是当 Spring 创建完这个 Bean，并把依赖都注入完成之后，自动执行这个方法。
     */
    @PostConstruct
    public void initTools() {
        for (BaseTool tool : tools) {
            toolMap.put(tool.getToolName(), tool);
            log.info("注册工具: {} -> {}", tool.getToolName(), tool.getDisplayName());
        }
        log.info("工具管理器初始化完成，共注册 {} 个工具", toolMap.size());
    }

    /**
     * 根据工具名称获取工具实例
     *
     * @param toolName 工具英文名称
     * @return 工具实例
     */
    public BaseTool getTool(String toolName) {
        return toolMap.get(toolName);
    }

    /**
     * 获取已注册的工具集合
     *
     * @return 工具实例集合
     */
    public BaseTool[] getAllTools() {
        return tools;
    }
}

