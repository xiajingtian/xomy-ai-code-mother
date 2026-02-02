package com.github.xomy.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.xomy.constant.ThumbConstant;
import com.github.xomy.exception.BusinessException;
import com.github.xomy.exception.ErrorCode;
import com.github.xomy.manager.cache.CacheManager;
import com.github.xomy.mapper.ThumbMapper;
import com.github.xomy.model.dto.DoThumbRequest;
import com.github.xomy.model.entity.Blog;
import com.github.xomy.model.entity.Thumb;
import com.github.xomy.model.entity.User;
import com.github.xomy.service.BlogService;
import com.github.xomy.service.ThumbService;
import com.github.xomy.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.ConcurrentHashMap;

/**
 *  服务层实现。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@Service("thumbServiceLocalCache")
@Slf4j
@RequiredArgsConstructor
public class ThumbServiceImpl extends ServiceImpl<ThumbMapper, Thumb> implements ThumbService{

    private final UserService userService;

    private final BlogService blogService;

    private final TransactionTemplate transactionTemplate;

    private final RedisTemplate<String,Object> redisTemplate;

    // 引入缓存管理
    private final CacheManager cacheManager;

    // 全局锁映射表：Key = 用户ID，value=锁对象(Long类型，避免自动装箱)
    private static final ConcurrentHashMap<Long,Long> USER_LOCK_MAP = new ConcurrentHashMap<>();

    @Override
    public Boolean doThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        Long userId = loginUser.getId();
        // 步骤1：获取/创建用户对应的锁对象（线程安全，避免重复创建）
        // putIfAbsent：如果key不存在，则put，返回null；如果key存在，则返回key对应的value
       Long lockObj = USER_LOCK_MAP.putIfAbsent(userId,userId);
       lockObj = lockObj == null ? userId : lockObj;
       try {
           // 步骤2：获取锁，使用synchronized锁定专属锁对象（细粒度锁，同一用户串行，不同用户并行）
           synchronized (lockObj) {
               // 编程式事务逻辑
               return transactionTemplate.execute(status -> {
                   Long blogId = doThumbRequest.getBlogId();
                   boolean exists = this.hasThumb(blogId, userId);
                   if (exists) {
                       throw new RuntimeException("User has already liked this blog");
                   }
                   boolean update = blogService.lambdaUpdate().eq(Blog::getId,blogId)
                           .setSql("thumbCount = thumbCount + 1").update();
                   Thumb thumb = new Thumb();
                   thumb.setUserId(userId);
                   thumb.setBlogId(blogId);
                   boolean success = update && this.save(thumb);
                   // 更新成功才执行
                   if (success) {
                       String hashKey = ThumbConstant.USER_THUMB_KEY_PREFIX + userId;
                       String fieldKey = blogId.toString();
                       Long realThumbId = thumb.getId();
                       redisTemplate.opsForHash().put(hashKey, fieldKey, realThumbId);
                       cacheManager.putIfPresent(hashKey, fieldKey, realThumbId);
                   }
                   return success;
               });
           }
       }finally {
           // 步骤4：释放锁
           USER_LOCK_MAP.remove(userId,lockObj);
       }
    }

    @Override
    public Boolean undoThumb(DoThumbRequest doThumbRequest, HttpServletRequest request) {
        if (doThumbRequest == null || doThumbRequest.getBlogId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Long userId = userService.getLoginUser(request).getId();
        Object lockObj = USER_LOCK_MAP.putIfAbsent(userId, userId);
        lockObj = lockObj == null ? userId : lockObj;
        try {
            synchronized (lockObj) {
                return transactionTemplate.execute(status -> {
                    Long blogId = doThumbRequest.getBlogId();
                    //Thumb thumb = this.lambdaQuery().eq(Thumb::getBlogId, blogId).eq(Thumb::getUserId, userId).one();
                    Object thumbObject = cacheManager.get(ThumbConstant.USER_THUMB_KEY_PREFIX + userId, blogId.toString());
                    if (null == thumbObject) {
                        throw new RuntimeException("User has not thumb this blog!");
                    }
                    Long thumbId = Long.valueOf(thumbObject.toString());
                    boolean update = blogService.lambdaUpdate()
                            .eq(Blog::getId, blogId)
                            .setSql("thumbCount = thumbCount - 1").update();
                    boolean success = update && this.removeById(thumbId);
                    if (success) {
                        String hashKey = ThumbConstant.USER_THUMB_KEY_PREFIX + userId;
                        String fieldKey = blogId.toString();
                        redisTemplate.opsForHash().delete(hashKey, fieldKey);
                        cacheManager.putIfPresent(hashKey, fieldKey, ThumbConstant.UN_THUMB_CONSTANT);
                    }
                    return success;
                });
            }
        }finally {
            USER_LOCK_MAP.remove(userId);
        }
    }

    @Override
    public Boolean hasThumb(Long blogId, Long userId) {
        Object thumbIdObj = cacheManager.get(ThumbConstant.USER_THUMB_KEY_PREFIX + userId, blogId.toString());
        if (thumbIdObj == null) {
            return false;
        }
        Long thumbId = (Long) thumbIdObj;
        return !thumbId.equals(ThumbConstant.UN_THUMB_CONSTANT);
    }

}
