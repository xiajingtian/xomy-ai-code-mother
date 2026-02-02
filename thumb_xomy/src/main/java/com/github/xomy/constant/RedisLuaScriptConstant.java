package com.github.xomy.constant;

import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

public class RedisLuaScriptConstant {

    /**
     * 点赞 lua 脚本
     * KEYS[1]  -- 临时计数键
     * KEYS[2]  -- 用户点赞状态键
     * ARGV[1]  -- 用户ID
     * ARGV[2]  -- 博客ID
     * 返回：
     * -1 : 已点赞
     * 1 : 操作成功
     */
    public static final RedisScript<Long> THUMB_SCRIPT = new DefaultRedisScript<>(
    """
            local tempThumbKey = KEYS[1] -- 临时计数器（如thumb:temp:{timeSlice}）
            local userThumbKey = KEYS[2] -- 用户点赞状态键（如thumb:{userId}）
            local userId = ARGV[1] -- 用户ID
            local blogId = ARGV[2] -- 博客ID
            -- 1.检查是否已点赞（避免重复操作）
            -- local thumbStatus = tonumber(redis.call('HGET',userThumbKey,blogId))
            if redis.call('HEXISTS',userThumbKey,blogId) == 1 then
                return -1
            end
            
            -- 2. 获取旧值（不存在则默认0）
            local hashKey = userId .. ':' .. blogId
            local oldNumber = tonumber(redis.call('HGET',tempThumbKey,hashKey) or 0)
            
            -- 3. 计算新值
            local newNumber = oldNumber + 1
            
            -- 4. 更新临时计数器
            redis.call('HSET',tempThumbKey,hashKey,newNumber)
            -- 5. 更新用户点赞状态 -- 用户已点赞未处理
            redis.call('HSET',userThumbKey,blogId,1)
            
            return 1 -- 返回1表示成功
            """,Long.class);

    /**
     * 取消点赞 Lua  脚本
     * KEYS[1]  -- 临时计数键
     * KEYS[2]  -- 用户点赞状态键
     * ARGV[1]  -- 用户ID
     * ARGV[2]  -- 博客ID
     * 返回：
     * -1 ：未点赞
     * 1 ： 取消点赞成功
     */
    public static final RedisScript<Long> UN_THUMB_SCRIPT = new DefaultRedisScript<>(
    """
            local tempThumbKey = KEYS[1] -- 临时计数键（如thumb:temp:{timeSlice}）
            local userThumbKey = KEYS[2] -- 用户点赞状态键（如thumb:{userId}）
            local userId = ARGV[1] -- 用户ID
            local blogId = ARGV[2] -- 博客ID
            
            -- 1. 检查用户是否已经点赞
            -- local thumbStatus = tonumber(redis.call('HGET',userThumbKey,blogId))
            if redis.call('HEXISTS',userThumbKey,blogId) ~= 1 then
                return -1
            end
            
            -- 2. 获取当前临时计数（若不存在则默认为0）
            local hashKey = userId .. ':' .. blogId
            local oldNumber = tonumber(redis.call('HGET',tempThumbKey,hashKey) or 0)
            
            -- 3. 计算新值
            local newNumber = oldNumber - 1
            
            -- 4. 更新临时计数器
            redis.call('HSET',tempThumbKey,hashKey,newNumber)
            
            -- 5. 更新用户点赞状态--取消点赞未处理
            redis.call('HDEL',userThumbKey,blogId)
            
            return 1 -- 取消点赞成功,返回1
            """,Long.class);

    /**
     * 点赞lua脚本
     * KEYS[1]  -- 用户点赞状态键
     * ARGV[1] -- 博客ID
     * 返回：
     * -1： 已点赞
     * 1： 操作成功
     */
    public static final RedisScript<Long> THUMB_SCRIPT_MQ = new DefaultRedisScript<>("""
            local userThumbKey = KEYS[1]
            local blogId = ARGV[1]
            
            -- 判断是否已经点赞
            if redis.call('HEXISTS', userThumbKey, blogId) == 1 then
                return -1
            end
            
            -- 添加点赞记录
            redis.call('HSET', userThumbKey,blogId, 1)
            return 1
            """,Long.class);

    public static final RedisScript<Long> UN_THUMB_SCRIPT_MQ = new DefaultRedisScript<>("""
            local userThumbKey = KEYS[1]
            local blogId = ARGV[1]
            
            -- 判断是否已点赞
            if redis.call('HEXISTS', userThumbKey, blogId) == 0 then
                return -1
            end
            
            -- 删除点赞记录
            redis.call('HDEL', userThumbKey, blogId)
            return 1
            """,Long.class);
}
