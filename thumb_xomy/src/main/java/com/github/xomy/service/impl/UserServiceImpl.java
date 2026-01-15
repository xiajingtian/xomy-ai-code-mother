package com.github.xomy.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.xomy.constant.UserConstant;
import com.github.xomy.model.entity.User;
import com.github.xomy.mapper.UserMapper;
import com.github.xomy.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.Collection;

/**
 *  服务层实现。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService{

    @Override
    public User getLoginUser(HttpServletRequest request) {
        return (User)request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
    }

}
