package com.tianji.promotion.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.utils.BeanUtils;
import com.tianji.common.utils.CollUtils;
import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.domain.po.ExchangeCode;
import com.tianji.promotion.domain.query.CodeQuery;
import com.tianji.promotion.domain.vo.CodePageVO;
import com.tianji.promotion.enums.ExchangeCodeStatus;
import com.tianji.promotion.mapper.ExchangeCodeMapper;
import com.tianji.promotion.service.IExchangeCodeService;
import com.tianji.promotion.utils.CodeUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static com.tianji.promotion.constants.PromotionConstants.COUPON_CODE_SERIAL_KEY;

@Service
@RequiredArgsConstructor
public class ExchangeCodeServiceImpl extends ServiceImpl<ExchangeCodeMapper, ExchangeCode> implements IExchangeCodeService {
    private final StringRedisTemplate redisTemplate;
    @Override
    @Async("generateExchangeCodeExecutor")
    public void asyncGenerateCode(Coupon coupon) {
        Integer totalNum = coupon.getTotalNum();
        //1.自增序列号
        Long result = redisTemplate.opsForValue().increment(COUPON_CODE_SERIAL_KEY, totalNum);
        if(result==null){
            return;
        }
        int maxSerialNum=result.intValue();
        List<ExchangeCode> list=new ArrayList<>();
        for (int serialNum = maxSerialNum-totalNum+1; serialNum <= maxSerialNum; serialNum++) {
            //2.生成兑换码
            String code = CodeUtil.generateCode(serialNum, coupon.getId());
            //3.保存到数据库
            ExchangeCode e = new ExchangeCode();
            e.setCode(code);
            e.setStatus(ExchangeCodeStatus.UNUSED);
            e.setId(serialNum);
            e.setExchangeTargetId(coupon.getId());
            e.setExpiredTime(coupon.getIssueEndTime());
            list.add(e);
        }
        saveBatch(list);

    }

    @Async("generateExchangeCodeExecutor")
    @Override
    public void myTest(){
        for (int i = 0; i < 100; i++) {
            System.out.println("---------"+Thread.currentThread().getName());
        }
    }

    @Override
    public PageDTO<CodePageVO> pageQuery(CodeQuery query) {
        Page<ExchangeCode> page = query()
                .eq(query.getId()!=null,"id",query.getId())
                .eq("status", query.getStatus())
                .page(query.toMpPageDefaultSortByCreateTimeDesc());
        List<ExchangeCode> records = page.getRecords();
        if(CollUtils.isEmpty(records)){
            return PageDTO.empty(page);
        }
        List<CodePageVO> list = BeanUtils.copyList(records, CodePageVO.class);
        return PageDTO.of(page,list);
    }
}
