package com.tianji.learning.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 积分排行榜表 points_board 对应的实体类
 */
@TableName("points_board")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PointsBoard implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.INPUT)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 积分值
     */
    private Integer points;

    /**
     * 排名（tinyint 范围：-128 ~ 127）
     */
    private Integer rank;

    /**
     * 赛季（smallint 范围：-32768 ~ 32767）
     */
    private Short season;

}