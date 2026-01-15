package com.github.xomy.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.github.xomy.model.entity.User;
import jakarta.servlet.http.HttpServletRequest;

/**
 *  服务层。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
public interface UserService extends IService<User> {
    User getLoginUser(HttpServletRequest request);
}
