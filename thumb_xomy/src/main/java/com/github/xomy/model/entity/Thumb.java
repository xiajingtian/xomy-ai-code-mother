package com.github.xomy.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 *  实体类。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@Data
@TableName("thumb")
public class Thumb {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private Long blogId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

}
