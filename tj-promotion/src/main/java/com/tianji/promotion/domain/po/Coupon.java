package com.tianji.promotion.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.tianji.promotion.enums.CouponStatus;
import com.tianji.promotion.enums.DiscountType;
import com.tianji.promotion.enums.ObtainType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 优惠券表（coupon）对应的实体类
 */
@TableName("coupon")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Coupon implements Serializable {

    private static final long serialVersionUID = 1L; // 序列化版本号

    /**
     * 主键ID
     */
    @TableId(value = "id",type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 优惠券名称
     */
    private String name;

    /**
     * 优惠券类型（1-默认/其他类型，可根据业务扩展）
     */
    private Integer type;

    /**
     * 折扣类型（如满减、直减、折扣等，由业务定义枚举）
     */
    private DiscountType discountType;

    /**
     * 是否特定商品可用（0-否，1-是）
     */
    @TableField("`specific`")
    private Boolean specific;

    /**
     * 折扣值（如折扣比例/直减金额，根据discountType决定含义）
     */
    private Integer discountValue;

    /**
     * 使用门槛金额（满多少可用）
     */
    private Integer thresholdAmount;

    /**
     * 最高优惠金额（防止大额订单优惠过多）
     */
    private Integer maxDiscountAmount;

    /**
     * 获取方式（0-通用领取，其他值代表不同渠道）
     */
    private ObtainType obtainWay;

    /**
     * 发放开始时间
     */
    private LocalDateTime issueBeginTime;

    /**
     * 发放结束时间
     */
    private LocalDateTime issueEndTime;

    /**
     * 有效期天数（按领取后N天计算，配合termBegin/EndTime使用）
     */
    private Integer termDays;

    /**
     * 有效期开始时间
     */
    private LocalDateTime termBeginTime;

    /**
     * 有效期结束时间
     */
    private LocalDateTime termEndTime;

    /**
     * 状态（1-启用，其他状态由业务定义，如0-停用、2-已过期）
     */
    private CouponStatus status;

    /**
     * 总发放数量
     */
    private Integer totalNum;

    /**
     * 已发放数量
     */
    private Integer issueNum;

    /**
     * 已使用数量
     */
    private Integer usedNum;

    /**
     * 单个用户限领数量
     */
    private Integer userLimit;

    /**
     * 扩展参数（JSON格式，用于存储额外配置）
     */
    private String extParam;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 创建人ID
     */
    private Long creater;

    /**
     * 更新人ID
     */
    private Long updater;


}