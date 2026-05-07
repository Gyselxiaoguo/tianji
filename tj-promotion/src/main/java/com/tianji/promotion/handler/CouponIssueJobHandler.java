package com.tianji.promotion.handler;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tianji.common.utils.CollUtils;
import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.enums.CouponStatus;
import com.tianji.promotion.service.ICouponService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CouponIssueJobHandler {
    private final ICouponService couponService;
    /**
     * 定时开始或结束发放优惠券
    */
    @XxlJob("couponIssueJobHandler")
    public void issueCoupon(){

        int index = XxlJobHelper.getShardIndex();
        int total = XxlJobHelper.getShardTotal();
        int pageNo=index+1;
        int pageSize=20;
        while (true){
            //1.分页查询可以开始发放的优惠券
            Page<Coupon> pageBegin = couponService.query()
                    .eq("status", CouponStatus.UN_ISSUE)
                    .le("issue_begin_time", LocalDateTime.now())
                    .page(new Page<>(pageNo, pageSize));
            List<Coupon> recordsBegin = pageBegin.getRecords();
            if(CollUtils.isEmpty(recordsBegin)){
                break;
            }
            //2.更新数据库
            List<Coupon> listBegin=new ArrayList<>();
            for (Coupon record : recordsBegin) {
                record.setStatus(CouponStatus.ISSUING);
                listBegin.add(record);
            }
            couponService.updateBatchById(listBegin);

            //3.分页查询可以结束发放的优惠券
            Page<Coupon> pageEnd = couponService.query()
                    .eq("status", CouponStatus.ISSUING)
                    .le("issue_end_time", LocalDateTime.now())
                    .page(new Page<>(pageNo, pageSize));
            List<Coupon> recordsEnd = pageEnd.getRecords();
            if(CollUtils.isEmpty(recordsEnd)){
                break;
            }
            //4.更新数据库
            List<Coupon> listEnd=new ArrayList<>();
            for (Coupon record : recordsEnd) {
                record.setStatus(CouponStatus.FINISHED);
                listEnd.add(record);
            }
            couponService.updateBatchById(listEnd);
            //3.翻页
            pageNo+=total;
        }
    }
}
