package com.tianji.promotion.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.promotion.domain.dto.CouponFormDTO;
import com.tianji.promotion.domain.dto.CouponIssueFormDTO;
import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.domain.query.CouponQuery;
import com.tianji.promotion.domain.vo.CouponPageVO;

import javax.validation.Valid;

public interface ICouponService extends IService<Coupon> {
    void saveCoupon(CouponFormDTO couponDto);

    PageDTO<CouponPageVO> queryPage(CouponQuery query);

    void issueCoupon(CouponIssueFormDTO formDTO);

    void alterById(@Valid CouponFormDTO dto);

    void deleteById(@Valid CouponFormDTO dto);

    CouponFormDTO queryById(Long id);

    void stopIssueById(Long id);
}
