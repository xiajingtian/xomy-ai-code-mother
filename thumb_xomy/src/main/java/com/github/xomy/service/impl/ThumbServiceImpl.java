package com.github.xomy.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.xomy.exception.BusinessException;
import com.github.xomy.exception.ErrorCode;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.ConcurrentHashMap;

/**
 *  服务层实现。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ThumbServiceImpl extends ServiceImpl<ThumbMapper, Thumb> implements ThumbService{

    private final UserService userService;

    private final BlogService blogService;

    private final TransactionTemplate transactionTemplate;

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
                   boolean exists = this.lambdaQuery().eq(Thumb::getUserId,userId).eq(Thumb::getBlogId,blogId).exists();
                   if (exists) {
                       throw new RuntimeException("用户已点赞");
                   }
                   boolean update = blogService.lambdaUpdate().eq(Blog::getId,blogId)
                           .setSql("thumbCount = thumbCount + 1").update();
                   Thumb thumb = new Thumb();
                   thumb.setUserId(userId);
                   thumb.setBlogId(blogId);
                   // 更新成功才执行
                   return update && this.save(thumb);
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
                    Thumb thumb = this.lambdaQuery().eq(Thumb::getBlogId, blogId).eq(Thumb::getUserId, userId).one();
                    if (null == thumb) {
                        throw new RuntimeException("用戶未点赞");
                    }
                    boolean update = blogService.lambdaUpdate()
                            .eq(Blog::getId, blogId)
                            .setSql("thumbCount = thumbCount - 1").update();
                    return update && this.removeById(thumb.getId());
                });
            }
        }finally {
            USER_LOCK_MAP.remove(userId);
        }
    }

}
