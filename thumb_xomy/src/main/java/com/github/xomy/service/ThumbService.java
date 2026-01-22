package com.github.xomy.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.github.xomy.model.dto.DoThumbRequest;
import com.github.xomy.model.entity.Thumb;
import jakarta.servlet.http.HttpServletRequest;

/**
 *  服务层。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
public interface ThumbService extends IService<Thumb> {
    /**
     * 点赞
     * @param doThumbRequest
     * @param request
     * @return
     */
    Boolean doThumb(DoThumbRequest doThumbRequest, HttpServletRequest request);

    Boolean undoThumb(DoThumbRequest doThumbRequest, HttpServletRequest request);

    Boolean hasThumb(Long   blogId,Long userId);
}
