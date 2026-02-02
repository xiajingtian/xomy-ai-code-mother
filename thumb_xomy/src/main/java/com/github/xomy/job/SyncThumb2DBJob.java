package com.github.xomy.job;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.xomy.mapper.BlogMapper;
import com.github.xomy.model.entity.Thumb;
import com.github.xomy.model.enums.ThumbTypeEnum;
import com.github.xomy.service.ThumbService;
import com.github.xomy.util.RedisKeyUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * 定时将Redis中的临时点赞数据同步到数据库
 *
 */
@Component
@Slf4j
public class SyncThumb2DBJob {

    @Resource
    private ThumbService thumbService;

    @Resource
    private BlogMapper blogMapper;

    @Resource
    private RedisTemplate<String,Object> redisTemplate;

    // @Scheduled(fixedRate = 10000)
    @Transactional(rollbackFor = Exception.class)
    public void run(){
        log.info("--------Start running to mysql...---------------");
        DateTime nowDate = DateUtil.date();
        // 如果秒数为0~9 则回到上一分钟的50秒
        int second = (DateUtil.second(nowDate) / 10 - 1) * 10;
        if (second == -10) {
            second = 50;
            // 回到上一分钟
            nowDate = DateUtil.offsetMinute(nowDate, -1);
        }
        String date = DateUtil.format(nowDate, "HH:mm:") + second;
        syncThumb2DBBYDate(date);
        log.info("--------End running to mysql...--------------");
    }

    public void syncThumb2DBBYDate(String date) {
        // 获取到临时点赞和取消点赞数据
        String tempThumbKey = RedisKeyUtil.getTempThumbKey(date);
        Map<Object,Object> allTempThumbMap = redisTemplate.opsForHash().entries(tempThumbKey);
        boolean thumbMapEmpty = CollUtil.isEmpty(allTempThumbMap);
        // 若当前时间date所获点赞操作集合为空，则终止本次操作
        if (thumbMapEmpty) {
            return;
        }
        // 同步点赞数据
        Map<Long,Long> blogThumbCountMap = new HashMap<>();
        ArrayList<Thumb> thumbList = new ArrayList<>();
        LambdaQueryWrapper<Thumb> wrapperRemove = new LambdaQueryWrapper<>();
        boolean needRemove = false;
        for (Object userIdBlogObj : allTempThumbMap.keySet()) {
            String userIdBlog = (String) userIdBlogObj;
            String[] userIdAndBlogId = userIdBlog.split(StrPool.COLON);
            Long userId = Long.valueOf(userIdAndBlogId[0]);
            Long  blogId = Long.valueOf(userIdAndBlogId[1]);
            // -1 取消点赞，1点赞
            Integer thumbType = Integer.valueOf(allTempThumbMap.get(userIdBlog).toString());
            if (thumbType == ThumbTypeEnum.INCR.getValue()) {
                Thumb thumb = new Thumb();
                thumb.setUserId(userId);
                thumb.setBlogId(blogId);
                thumbList.add(thumb);
            } else if (thumbType == ThumbTypeEnum.DECR.getValue()) {
                // 拼接查询条件，批量删除
                needRemove = true;
                wrapperRemove.or().eq(Thumb::getUserId, userId).eq(Thumb::getBlogId, blogId);
            } else {
                if (thumbType != ThumbTypeEnum.NON.getValue()) {
                    log.warn("----------Data exception : {}---------", userId + "," + blogId + "," + thumbType);
                }
                continue;
            }
            // 计算点赞增量
            blogThumbCountMap.put(blogId, blogThumbCountMap.getOrDefault(blogId, 0L) + thumbType);
        }
        // 批量插入
        thumbService.saveBatch(thumbList);
        // 批量删除
        if (needRemove) {
            thumbService.remove(wrapperRemove);
        }
        // 批量更新点赞数
        if (!blogThumbCountMap.isEmpty()) {
            blogMapper.batchUpdateThumbCount(blogThumbCountMap);
        }
        // 异步删除用户点赞状态
       asyncHandleThumbStatus(tempThumbKey);
    }

    @Async
    public void asyncHandleThumbStatus(String tempThumbKey) {
        try{
            redisTemplate.delete(tempThumbKey);
        }catch (Exception e){
            log.error("Exception -- asyncHandleThumbStatus--- ",e);
        }
    }
}
