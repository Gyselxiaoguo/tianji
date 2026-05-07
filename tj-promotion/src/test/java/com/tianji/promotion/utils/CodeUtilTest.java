package com.tianji.promotion.utils;

import com.tianji.promotion.domain.po.Coupon;
import com.tianji.promotion.domain.po.ExchangeCode;
import com.tianji.promotion.enums.ExchangeCodeStatus;
import com.tianji.promotion.service.IExchangeCodeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.annotation.Async;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.tianji.promotion.constants.PromotionConstants.COUPON_CODE_SERIAL_KEY;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest
class CodeUtilTest {
    @Autowired
    private IExchangeCodeService codeService;
    @Test
    void testCodeUtil(){
        String s = CodeUtil.generateCode(1, 4);
        System.out.println(s);

        long l = CodeUtil.parseCode(s);
        System.out.println(l);
        System.out.println("++++++++++++++++++++++++");
        String s1 = CodeUtil.generateCode(2, 4);
        System.out.println(s1);

        long l1 = CodeUtil.parseCode(s1);
        System.out.println(l1);

    }

    @Test
    void testAsyncGenerateCode() throws InterruptedException {
        codeService.myTest();
        codeService.myTest();
        codeService.myTest();
        codeService.myTest();
        codeService.myTest();

        TimeUnit.SECONDS.sleep(5);
    }
}