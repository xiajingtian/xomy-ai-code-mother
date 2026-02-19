package com.github.xomy;

import cn.hutool.core.util.RandomUtil;
import com.github.xomy.model.entity.User;
import com.github.xomy.service.UserService;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@AutoConfigureMockMvc
class ThumbBackendApplicationTests {

    @Resource
    private UserService userService;

    @Resource
    private MockMvc mockMvc;

    // 常量配置
    private static final String CSV_FILE_PATH = "D:\\Data\\session_output.csv";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    // Session 过期时间（手动设置为1天，单位：秒），需和application.yml中配置一致
    private static final int SESSION_EXPIRE_SECONDS = 86400;

    @Test
    void addUser() {
        for (int i = 0; i < 50000; i++) {
            User user = new User();
            user.setUsername(RandomUtil.randomString(6));
            userService.save(user);
        }
    }




    @Test
    void testLoginAndExportSessionToCsv() throws Exception {
        List<User> list = userService.list();
        if (list.isEmpty()) {
            System.out.println("⚠️ 无用户数据，无需执行登录测试");
            return;
        }

        // 1. 检查并创建D:\Data目录（避免目录不存在报错）
        File csvFile = new File(CSV_FILE_PATH);
        File parentDir = csvFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        // 2. 写入CSV（try-with-resources自动关流）
        try (PrintWriter writer = new PrintWriter(new FileWriter(CSV_FILE_PATH, true))) {
            // 仅文件为空时写表头（修复重复表头问题）
            if (!csvFile.exists() || csvFile.length() == 0) {
                writer.println("userId,sessionId,createTime,expireTime,expireSeconds");
            }

            for (User user : list) {
                long testUserId = user.getId();

                // 模拟登录生成Session
                MvcResult result = mockMvc.perform(get("/user/login")
                                .param("userId", String.valueOf(testUserId))
                                .contentType(MediaType.APPLICATION_JSON))
                        .andReturn();

                // 提取Session ID
                List<String> setCookieHeaders = result.getResponse().getHeaders("Set-Cookie");
                assertThat(setCookieHeaders).isNotEmpty();

                String sessionId = setCookieHeaders.stream()
                        .filter(cookie -> cookie.startsWith("SESSION"))
                        .map(cookie -> cookie.split(";")[0])
                        .findFirst()
                        .orElseThrow(() -> new RuntimeException("No SESSION found in response for user: " + testUserId));

                String sessionValue = sessionId.split("=")[1];

                // 计算Session过期时间（生成时间 + 过期秒数）
                LocalDateTime createTime = LocalDateTime.now();
                LocalDateTime expireTime = createTime.plusSeconds(SESSION_EXPIRE_SECONDS);

                // 写入CSV：用户ID、SessionID、生成时间、过期时间、过期秒数
                writer.printf("%d,%s,%s,%s,%d%n",
                        testUserId,
                        sessionValue,
                        createTime.format(TIME_FORMATTER),
                        expireTime.format(TIME_FORMATTER),
                        SESSION_EXPIRE_SECONDS);

                System.out.printf("✅ 写入 CSV：用户%d -> Session[%s]，过期时间：%s%n",
                        testUserId, sessionValue, expireTime.format(TIME_FORMATTER));
            }
        } catch (Exception e) {
            System.err.println("❌ 写入CSV失败：" + e.getMessage());
            throw e;
        }
    }
}

