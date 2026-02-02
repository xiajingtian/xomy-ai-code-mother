package com.github.xomy.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.xomy.constant.RedisLuaScriptConstant;
import com.github.xomy.constant.ThumbConstant;
import com.github.xomy.exception.BusinessException;
import com.github.xomy.exception.ErrorCode;
import com.github.xomy.listener.thumb.msg.ThumbEvent;
import com.github.xomy.mapper.ThumbMapper;
import com.github.xomy.model.dto.DoThumbRequest;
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
import org.springframework.pulsar.core.PulsarTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;


/**
 *  服务层实现。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@Service("thumbService")
@Slf4j
@RequiredArgsConstructor
public class ThumbServiceMQImpl extends ServiceImpl<ThumbMapper, Thumb> implements ThumbService{

    private final UserService userService;

    private final RedisTemplate<String,Object> redisTemplate;

    private final PulsarTemplate<ThumbEvent> pulsarTemplate;

    @Override
    public Boolean doThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        Long userId = loginUser.getId();
        Long blogId = doThumbRequest.getBlogId();
        // Redis key
        String userThumbKey = RedisKeyUtil.getUserThumbKey(userId);

        // 执行Lua 脚本
        long result = redisTemplate.execute(
                        RedisLuaScriptConstant.THUMB_SCRIPT_MQ,
                        List.of(userThumbKey),
                        blogId);
        if (LuaStatusEnum.FAIL.getValue() == result) {
            throw new RuntimeException("User already liked the blog" + "|"+userId+"|"+blogId);
        }
        ThumbEvent thumbEvent = ThumbEvent.builder()
                .blogId(blogId)
                .userId(userId)
                .type(ThumbEvent.EventType.INCR)
                .eventTime(LocalDateTime.now())
                .build();
        pulsarTemplate.sendAsync("thumb-topic", thumbEvent).exceptionally(ex -> {
            redisTemplate.opsForHash().delete(userThumbKey, blogId.toString(), true);
            log.error("ThumbEvent send failed: userId={}, blogId={}", userId, blogId, ex);
            return null;
        });

        return true;
    }

    @Override
    public Boolean undoThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long userId = userService.getLoginUser(request).getId();
        Long blogId = doThumbRequest.getBlogId();
        String userThumbKey = RedisKeyUtil.getUserThumbKey(userId);
        // 执行lua脚本，点赞记录从Redis删除
        long result = redisTemplate.execute(
                RedisLuaScriptConstant.UN_THUMB_SCRIPT_MQ,
                List.of(userThumbKey),
                blogId
        );
        // 根据返回值处理结果
        log.info("undoThumb result:{}", result + "|"+userId+"|"+blogId);
        if (LuaStatusEnum.FAIL.getValue() == result) {
            throw  new RuntimeException("User already undo thumb" + "|"+userId+"|"+blogId);
        }
        ThumbEvent thumbEvent = ThumbEvent.builder()
                .blogId(blogId)
                .userId(userId)
                .type(ThumbEvent.EventType.DECR)
                .eventTime(LocalDateTime.now())
                .build();

        pulsarTemplate.sendAsync("thumb-topic", thumbEvent).exceptionally(
                ex -> {
                    redisTemplate.opsForHash().put(userThumbKey, blogId.toString(), true);
                    log.error("send un_thumb event error", ex);
                    return null;
                }
        );
        return true;
    }

    @Override
    public Boolean hasThumb(Long blogId, Long userId) {
        return redisTemplate.opsForHash().hasKey(ThumbConstant.USER_THUMB_KEY_PREFIX + userId, blogId.toString());
    }

}
