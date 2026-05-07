package com.tianji.promotion.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 优惠券使用范围表（coupon_scope）对应的实体类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
@TableName("coupon_scope")
public class CouponScope implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 范围类型（如：商品分类/商品/品牌等，业务自定义枚举）
     */
    private Integer type;

    /**
     * 优惠券ID（关联 coupon 表的主键）
     */
    private Long couponId;

    /**
     * 业务ID（如商品ID、分类ID、品牌ID等，根据type区分含义）
     */
    private Long bizId;
}