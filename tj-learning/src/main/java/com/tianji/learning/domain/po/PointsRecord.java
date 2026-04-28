package com.tianji.learning.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tianji.learning.enums.PointsRecordType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 积分记录表 points_record 对应的实体类
 */
@TableName("points_record")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PointsRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID（自增）
     */
    @TableId(value = "id",type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 积分类型（tinyint，可表示 0-127，如 1=签到、2=任务、3=扣减）
     */
    private PointsRecordType type;

    /**
     * 本次积分变动值（tinyint，范围 -128~127）
     */
    private Integer points;

    /**
     * 创建时间（数据库默认 CURRENT_TIMESTAMP）
     */
    private LocalDateTime createTime;

}