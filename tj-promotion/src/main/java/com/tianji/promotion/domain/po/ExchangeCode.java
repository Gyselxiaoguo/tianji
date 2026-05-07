package com.tianji.promotion.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tianji.promotion.enums.ExchangeCodeStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 兑换码表（exchange_code）对应的实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@TableName("exchange_code")
public class ExchangeCode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.INPUT)
    private Integer id;

    /**
     * 兑换码
     */
    private String code;

    /**
     * 状态（1-未兑换，2-已兑换，3-已过期等，业务自定义）
     */
    private ExchangeCodeStatus status;

    /**
     * 兑换用户ID（0表示未被兑换）
     */
    private Long userId;

    /**
     * 兑换码类型（1-优惠券，其他值代表其他类型）
     */
    private Integer type;

    /**
     * 兑换目标ID（如优惠券ID）
     */
    private Long exchangeTargetId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 过期时间
     */
    private LocalDateTime expiredTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}