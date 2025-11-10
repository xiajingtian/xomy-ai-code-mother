package com.example.xomyaicodemother.controller;

import com.example.xomyaicodemother.common.BaseResponse;
import com.example.xomyaicodemother.common.ResultUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/health")
public class HealthController {

    // 测试代码提交
    @GetMapping("/")
    public BaseResponse<String> healthCheak () {
        return ResultUtils.success("ok");
    }
}
