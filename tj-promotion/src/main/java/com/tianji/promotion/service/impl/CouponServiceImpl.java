package com.tianji.promotion.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.StringUtils;
import com.tianji.promotion.domain.dto.CouponFormDTO;
import com.tianji.promotion.domain.dto.CouponIssueFormDTO;
import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.domain.po.CouponScope;
import com.tianji.promotion.domain.query.CouponQuery;
import com.tianji.promotion.domain.vo.CouponPageVO;
import com.tianji.promotion.enums.CouponStatus;
import com.tianji.promotion.enums.ObtainType;
import com.tianji.promotion.mapper.CouponMapper;
import com.tianji.promotion.service.ICouponScopeService;
import com.tianji.promotion.service.ICouponService;
import com.tianji.promotion.service.IExchangeCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CouponServiceImpl extends ServiceImpl<CouponMapper, Coupon> implements ICouponService {
    private final ICouponScopeService scopeService;
    private final IExchangeCodeService codeService;

    @Override
    @Transactional
    public void saveCoupon(CouponFormDTO couponDto) {
        //1.保存优惠券信息
        Coupon coupon = BeanUtils.copyBean(couponDto, Coupon.class);
        save(coupon);
        //2.保存优惠券作用范围信息
        if(!couponDto.getSpecific()){
            //2.1.没有限定
            return;
        }
        Long couponId = coupon.getId();
        saveCouponScope(couponDto, couponId);

    }

    private void saveCouponScope(CouponFormDTO couponDto, Long couponId) {
        List<Long> bizIds = couponDto.getScopes();
        if(CollUtils.isEmpty(bizIds)){
            throw new BizIllegalException("限定信息不能为空！");
        }
        List<CouponScope> couponScopeList = bizIds.stream()
                .map(bizId -> new CouponScope().setBizId(bizId).setCouponId(couponId).setType(1))
                .collect(Collectors.toList());
        scopeService.saveBatch(couponScopeList);
    }

    @Override
    public PageDTO<CouponPageVO> queryPage(CouponQuery query) {
        //1.分页查询
        Integer type = query.getType();
        Integer status = query.getStatus();
        String name = query.getName();
        Page<Coupon> page = query()
                .eq(type != null, "type", type)
                .eq(status != null, "status", status)
                .like(StringUtils.isNotEmpty(name), "name", name)
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<Coupon> records = page.getRecords();
        if(CollUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }
        //2.封装
        List<CouponPageVO> vos = BeanUtils.copyList(records, CouponPageVO.class);
        return PageDTO.of(page,vos);
    }

    @Override
    public void issueCoupon(CouponIssueFormDTO formDTO) {
        //1.处于待发放/暂停状态的优惠券才可以发放
        Long couponId = formDTO.getId();
        Coupon coupon = getById(couponId);
        if(coupon==null){
            throw new BizIllegalException("没有此优惠券");
        }
        CouponStatus status = coupon.getStatus();
        if(status!=CouponStatus.DRAFT&&status!=CouponStatus.PAUSE){
            throw new BizIllegalException("待发放/暂停状态的优惠券才可以发放");
        }
        //2.根据有无领取开始时间来判断发放方式
        LocalDateTime issueBeginTime = formDTO.getIssueBeginTime();
        if(issueBeginTime==null||issueBeginTime.isBefore(LocalDateTime.now())){
            //2.1.立刻发放
            coupon.setIssueBeginTime(LocalDateTime.now());
//            coupon.setStatus(CouponStatus.ISSUING);
        }else {
            //2.2.定时发放
            coupon.setIssueBeginTime(formDTO.getIssueBeginTime());
//            coupon.setStatus(CouponStatus.UN_ISSUE);
        }
        coupon.setIssueEndTime(formDTO.getIssueEndTime());
        coupon.setTermBeginTime(formDTO.getTermBeginTime());
        coupon.setTermEndTime(formDTO.getTermEndTime());
        coupon.setTermDays(formDTO.getTermDays());
        //3.更新优惠券
        updateById(coupon);
        //4.生成兑换码:优惠券类型，待发放状态
        if(coupon.getStatus()==CouponStatus.DRAFT&&coupon.getObtainWay()== ObtainType.ISSUE){
            codeService.asyncGenerateCode(coupon);
        }
    }

    @Override
    @Transactional
    public void alterById(CouponFormDTO dto) {
        //1.根据id查询优惠券
        Coupon coupon = getById(dto.getId());
        if(coupon==null){
            throw new BizIllegalException("该优惠券不存在");
        }
        //2.判断是否为 待发放状态
        if(coupon.getStatus()!=CouponStatus.DRAFT){
            throw new BizIllegalException("只有待发放状态的优惠券才能修改");
        }
        //3.更新
        Coupon c = BeanUtils.copyBean(dto, Coupon.class);
        updateById(c);
        //4.删除原来的优惠券使用范围
        List<CouponScope> couponScopes = scopeService.query()
                .eq("coupon_id", dto.getId())
                .list();
        List<Long> couponScopeIds = couponScopes.stream()
                .map(CouponScope::getId).collect(Collectors.toList());
        scopeService.removeByIds(couponScopeIds);
        //5.新增新的使用范围
        saveCouponScope(dto, dto.getId());
    }

    @Override
    public void deleteById(CouponFormDTO dto) {
        //1.根据id查询优惠券
        Coupon coupon = getById(dto.getId());
        if(coupon==null){
            throw new BizIllegalException("该优惠券不存在");
        }
        //2.判断是否为 待发放状态
        if(coupon.getStatus()!=CouponStatus.DRAFT){
            throw new BizIllegalException("只有待发放状态的优惠券才能删除");
        }
        //3.删除
        removeById(dto.getId());
    }

    @Override
    public CouponFormDTO queryById(Long id) {
        //1.查询优惠券数据库
        Coupon coupon = getById(id);
        CouponFormDTO dto = BeanUtils.copyBean(coupon, CouponFormDTO.class);
        //2.查询优惠券的使用范围，
        List<CouponScope> couponScopes = scopeService.query()
                .eq("coupon_id", id)
                .list();
        List<Long> scopes = couponScopes.stream()
                .map(CouponScope::getBizId).collect(Collectors.toList());
        dto.setScopes(scopes);
        //3.封装返回
        return dto;
    }

    @Override
    public void stopIssueById(Long id) {
        //1.判断是否处于发放中
        Coupon coupon = getById(id);
        if(coupon==null||coupon.getStatus()!=CouponStatus.ISSUING){
            throw new BizIllegalException("优惠券不存在/只能暂停发放中的优惠券");
        }
        //2.修改状态为暂停
        coupon.setStatus(CouponStatus.PAUSE);
        //3.更新
        updateById(coupon);
    }

}
