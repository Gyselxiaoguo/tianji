package com.tianji.learning.service.impl;

import com.tianji.common.autoconfigure.mq.RabbitMqHelper;
import com.tianji.common.exceptions.BizIllegalException;
import com.tianji.common.utils.BooleanUtils;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.po.PointsRecord;
import com.tianji.learning.domain.vo.SignResultVO;
import com.tianji.learning.enums.PointsRecordType;
import com.tianji.learning.mq.SignInMessage;
import com.tianji.learning.service.IPointsRecordService;
import com.tianji.learning.service.ISignRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.tianji.common.constants.MqConstants.Exchange.LEARNING_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.SIGN_IN;
import static com.tianji.learning.constants.RedisConstants.SIGN_RECORD_KEY_PREFIX;

@Service
@RequiredArgsConstructor
public class SignRecordServiceImpl implements ISignRecordService {
    private final StringRedisTemplate redisTemplate;
    private final RabbitMqHelper mqHelper;
    @Override
    public SignResultVO sign() {
        //1.签到
        Long userId = UserContext.getUser();
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern(":yyyyMM");
        String yearAndMouth = dtf.format(now);
        String key=SIGN_RECORD_KEY_PREFIX+userId+yearAndMouth;
        int day = now.getDayOfMonth();
        Boolean exist = redisTemplate.opsForValue().setBit(key, day - 1, true);
        if(BooleanUtils.isTrue(exist)){
            //已签过到
            throw new BizIllegalException("不允许重复签到");
        }
        //2.计算连续签到天数
        int signDays=getSignCount(key,day);
        //3.TODO 计算签到得分
        int rewardPoints=0;
        switch (signDays){
            case 7:
                rewardPoints=10;
                break;
            case 14:
                rewardPoints=20;
                break;
            case 28:
                rewardPoints=40;
                break;
        }
        //4.TODO 保存积分明细记录
        mqHelper.send(LEARNING_EXCHANGE,SIGN_IN, SignInMessage.Of(userId,rewardPoints+1));
        //5.封装
        SignResultVO vo = new SignResultVO();
        vo.setSignDays(signDays);
        vo.setSignPoints(rewardPoints);
        return vo;
    }

    @Override
    public List<Integer> querySignRecord() {
        //1.获得当前用户id
        Long userId = UserContext.getUser();
        //2.查询本月哪些天签到
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern(":yyyyMM");
        String yearAndMouth = dtf.format(now);
        String key=SIGN_RECORD_KEY_PREFIX+userId+yearAndMouth;
        int len = now.getDayOfMonth();
        List<Long> list = redisTemplate.opsForValue().bitField(key, BitFieldSubCommands.create()
                .get(BitFieldSubCommands.BitFieldType.unsigned(len)).valueAt(0));
        if(CollUtils.isEmpty(list)){
            return CollUtils.emptyList();
        }
        //3.转换
        int dicimalNum = list.get(0).intValue();
        List<Integer> BList=new ArrayList<>();
        while (len>0){
            BList.add((dicimalNum&1)==1?1:0);
            len--;
            dicimalNum>>>=1;
        }
        Collections.reverse(BList);
        return BList;
    }

    private int getSignCount(String key, int len) {
        int count=0;
        //2.1.得到本月到今天为止的10进制数
        List<Long> list = redisTemplate.opsForValue().bitField(key,
                BitFieldSubCommands.create()
                        .get(BitFieldSubCommands.BitFieldType.unsigned(len)).valueAt(0));
        if(CollUtils.isEmpty(list)){
            return count;
        }
        int num = list.get(0).intValue();
        //2.2.与 1进行 & 运算
        while ((num&1)!=0){
            num >>>= 1; //无符号右移
            count++;
        }
        return count;
    }
}
