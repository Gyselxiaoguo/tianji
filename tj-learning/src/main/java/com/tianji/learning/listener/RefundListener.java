package com.tianji.learning.listener;

import com.tianji.api.dto.trade.OrderBasicDTO;
import com.tianji.common.constants.MqConstants;
import com.tianji.learning.service.ILearningLessonService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefundListener {
    private final ILearningLessonService learningLessonService;
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "learning.lesson.refund.queue"),
            exchange = @Exchange(name = MqConstants.Exchange.ORDER_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = MqConstants.Key.ORDER_REFUND_KEY
    ))
    public void listenRefund(OrderBasicDTO orderBasicDTO){
        //1.健壮性判断
        if(orderBasicDTO==null||orderBasicDTO.getUserId()==null||orderBasicDTO.getOrderId()==null
                ||orderBasicDTO.getCourseIds().isEmpty()){
            return;
        }
        //2.处理
        learningLessonService.refund(orderBasicDTO.getUserId(),orderBasicDTO.getCourseIds().get(0));
    }
}
