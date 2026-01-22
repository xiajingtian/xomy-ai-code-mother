package com.github.xomy.model.enums;

import lombok.Getter;

/**
 * 点赞类型
 */
@Getter
public enum ThumbTypeEnum {
    // 点赞
    INCR(1),
    // 取消点赞
    DECR(-1),

    // 点赞未处理
    INCR_INIT(10),
    // 点赞已处理
    INCR_DONE(11),
    // 取消点赞未处理
    DECR_INIT(-10),
    // 取消点赞已处理
    DECR_DONE(-11),
    // 不发生变化
    NON(0),
    ;

    private final int value;

    ThumbTypeEnum(int value) {
        this.value = value;
    }
}
