package com.github.xomy.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.github.xomy.model.entity.Blog;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
 *  映射层。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
public interface BlogMapper extends BaseMapper<Blog> {
    void batchUpdateThumbCount(@Param("countMap")Map<Long,Long> countMap);
}
