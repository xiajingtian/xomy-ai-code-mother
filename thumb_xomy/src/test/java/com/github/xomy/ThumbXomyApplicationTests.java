package com.github.xomy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class ThumbXomyApplicationTests {

    @Test
    public void contextLoads() {
        System.out.println(getUserThumbKey(1L));
    }


    public static String getUserThumbKey (Long userId) {
        return ThumbConstantTest.TEMP_THUMB_KEY_PREFIX.formatted(userId.toString());
    }
}
