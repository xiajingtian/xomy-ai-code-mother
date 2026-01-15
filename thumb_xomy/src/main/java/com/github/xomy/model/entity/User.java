package com.github.xomy.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 *  实体类。
 *
 * @author <a href="https://github.com/xiajingtian">程序员夏</a>
 */
@Data
@TableName("user")
public class User{

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String username;

}
