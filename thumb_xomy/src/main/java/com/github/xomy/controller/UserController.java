package com.github.xomy.controller;

import com.github.xomy.common.BaseResponse;
import com.github.xomy.common.ResultUtils;
import com.github.xomy.constant.UserConstant;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.beans.factory.annotation.Autowired;
import com.github.xomy.model.entity.User;
import com.github.xomy.service.UserService;
import org.springframework.web.bind.annotation.RestController;

/**
 *  控制层。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/login")
    public BaseResponse<User> login(long userId, HttpServletRequest request){
        User user = userService.getById(userId);
        request.getSession().setAttribute(UserConstant.USER_LOGIN_STATE, user);
        return ResultUtils.success(user);
    }

    @GetMapping("/getLoginUser")
    public BaseResponse<User> getLoginUser(HttpServletRequest request){
        User loginUser = (User) request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        return ResultUtils.success(loginUser);
    }

}
