package com.tianji.promotion.controller;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.promotion.domain.dto.CouponFormDTO;
import com.tianji.promotion.domain.dto.CouponIssueFormDTO;
import com.tianji.promotion.domain.query.CouponQuery;
import com.tianji.promotion.domain.vo.CouponPageVO;
import com.tianji.promotion.service.ICouponService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/coupons")
@RequiredArgsConstructor
@Slf4j
@Api("优惠券相关接口")
public class CouponController {
    private final ICouponService couponService;

    @PostMapping
    @ApiOperation("新增优惠券")
    public void saveCoupon(@Valid @RequestBody CouponFormDTO couponDto){
        couponService.saveCoupon(couponDto);
    }

    @GetMapping("/page")
    @ApiOperation("分页查询")
    public PageDTO<CouponPageVO> queryPage(CouponQuery query){
        return couponService.queryPage(query);
    }

    @PutMapping("/{id}/issue")
    @ApiOperation("发放优惠券")
    public void issueCoupon(@RequestBody CouponIssueFormDTO formDTO){
        couponService.issueCoupon(formDTO);
    }

    @PutMapping("/{id}")
    @ApiOperation("修改优惠券")
    public void alterById(@Valid @RequestBody CouponFormDTO dto){
        couponService.alterById(dto);
    }

    @DeleteMapping("/{id}")
    @ApiOperation("删除优惠券")
    public void deleteById(@Valid @RequestBody CouponFormDTO dto){
        couponService.deleteById(dto);
    }

    @GetMapping("/{id}")
    @ApiOperation("根据id查询优惠券")
    public CouponFormDTO queryById(@PathVariable Long id){
        return couponService.queryById(id);
    }

    @PutMapping("/{id}/pause")
    @ApiOperation("暂停发放")
    public void stopIssueById(@PathVariable Long id){
        couponService.stopIssueById(id);
    }


}
