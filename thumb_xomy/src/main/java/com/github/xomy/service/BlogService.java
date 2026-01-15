package com.github.xomy.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.github.xomy.model.vo.BlogVO;
import com.github.xomy.model.entity.Blog;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

/**
 *  服务层。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
public interface BlogService extends IService<Blog> {
    BlogVO getBlogVOById(long blogId, HttpServletRequest request);

    List<BlogVO> getBlogVOList(List<Blog> blogList, HttpServletRequest request);
}
