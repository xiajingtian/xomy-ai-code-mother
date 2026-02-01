package com.github.xomy.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.xomy.constant.RedisLuaScriptConstant;
import com.github.xomy.constant.ThumbConstant;
import com.github.xomy.exception.BusinessException;
import com.github.xomy.exception.ErrorCode;
import com.github.xomy.mapper.ThumbMapper;
import com.github.xomy.model.dto.DoThumbRequest;
import com.github.xomy.model.entity.Blog;
import com.github.xomy.model.entity.Thumb;
import com.github.xomy.model.entity.User;
import com.github.xomy.model.enums.LuaStatusEnum;
import com.github.xomy.service.BlogService;
import com.github.xomy.service.ThumbService;
import com.github.xomy.service.UserService;
import com.github.xomy.util.RedisKeyUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;

/**
 *  服务层实现。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@Service("thumbServiceRedis")
@Slf4j
@RequiredArgsConstructor
public class ThumbServiceRedisImpl extends ServiceImpl<ThumbMapper, Thumb> implements ThumbService{

    private final UserService userService;

    private final BlogService blogService;

    private final RedisTemplate<String,Object> redisTemplate;

    @Override
    public Boolean doThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        Long userId = loginUser.getId();
        Long blogId = doThumbRequest.getBlogId();
        String timeSlice = getTimeSlice();
        // Redis key
        String tempThumbKey = RedisKeyUtil.getTempThumbKey(timeSlice);
        String userThumbKey = RedisKeyUtil.getUserThumbKey(userId);

        // 执行Lua 脚本
        long result = redisTemplate.execute(
                        RedisLuaScriptConstant.THUMB_SCRIPT,
                        Arrays.asList(tempThumbKey,userThumbKey),
                        userId,
                        blogId);
        if (LuaStatusEnum.FAIL.getValue() == result) {
            throw new RuntimeException("User already liked the blog" + "|"+tempThumbKey+"|"+userThumbKey);
        }
        // 更新成功
        return LuaStatusEnum.SUCCESS.getValue() == result;
    }

    @Override
    public Boolean undoThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long userId = userService.getLoginUser(request).getId();
        Long blogId = doThumbRequest.getBlogId();
        // 获取当前时间片
        String timeSlice = getTimeSlice();
        // Redis key
        String tempThumbKey = RedisKeyUtil.getTempThumbKey(timeSlice);
        String userThumbKey = RedisKeyUtil.getUserThumbKey(userId);
        // 执行Lua脚本
        long result = redisTemplate.execute(
                RedisLuaScriptConstant.UN_THUMB_SCRIPT,
                Arrays.asList(tempThumbKey,userThumbKey),
                userId,
                blogId);
        // 根据返回值处理结果
        log.info("undoThumb result:{}", result + "|"+tempThumbKey+"|"+userThumbKey);
        if (LuaStatusEnum.FAIL.getValue() == result) {
            throw  new RuntimeException("User already undo thumb" + "|"+tempThumbKey+"|"+userThumbKey);
        }
        return LuaStatusEnum.SUCCESS.getValue() == result;
    }

    private String getTimeSlice() {
        DateTime nowDate = DateUtil.date();
        // 获取到当前时间前最近的十分位整数秒，比如当前 11:20:23，获取11:20:20
        return DateUtil.format(nowDate,"HH:mm:") + (nowDate.second() / 10 * 10);
    }

    @Override
    public Boolean hasThumb(Long blogId, Long userId) {
        return redisTemplate.opsForHash().hasKey(ThumbConstant.USER_THUMB_KEY_PREFIX + userId, blogId.toString());
    }

}
