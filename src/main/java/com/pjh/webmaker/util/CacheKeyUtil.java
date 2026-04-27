package com.pjh.webmaker.util;


import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;

/**
 * 缓存 key 生成工具类
 * 不直接使用object作为key键缓存，而是将object变成哈希值，这样即保证key唯一，又减少存储空间占用
 */
public class CacheKeyUtil {


    /**
     * 把object转换为哈希值
     * @param obj 对象实例
     * @return 根据对象生成的md5哈希
     *
     * 1.SON序列化：确保对象内容的一致性，相同内容的对象生成相同的字符串
     * 2.MD5哈希：将长字符串转换为固定长度的字符串，避免Redis key过长
     * 3.边界处理：正确处理ul值和空参数的情况
     */
    public static String generateCacheKey(Object obj) {
        if(obj==null){
            return DigestUtil.md5Hex("null");
        }
        String jsonStr = JSONUtil.toJsonStr(obj);
        return DigestUtil.md5Hex(jsonStr);
    }
}
