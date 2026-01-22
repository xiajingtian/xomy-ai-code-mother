package com.github.xomy.model.enums;

import lombok.Getter;

@Getter
public enum LuaStatusEnum {
    // 成功
    SUCCESS(1L),
    // 失败
    FAIL(-1L),
    ;

    private final Long value;

    LuaStatusEnum(Long value) {
        this.value = value;
    }

}
