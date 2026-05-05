package com.tianji.learning.mq;

import com.tianji.learning.enums.PointsRecordType;
import com.tianji.learning.service.IPointsRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import static com.tianji.common.constants.MqConstants.Exchange.LEARNING_EXCHANGE;
import static com.tianji.common.constants.MqConstants.Key.*;

@Component
@RequiredArgsConstructor
public class LearningPointsListener {
    private final IPointsRecordService recordService;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "qa.points.queue",durable = "true"),
            exchange = @Exchange(name = LEARNING_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = WRITE_REPLY
    ))
    public void listenWriteReplyMessage(Long userId){
        recordService.addPointsRecord(userId,5, PointsRecordType.QA);
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "sign.points.queue",durable = "true"),
            exchange = @Exchange(name = LEARNING_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = SIGN_IN
    ))
    public void listenSignInMessage(SignInMessage message){
        recordService.addPointsRecord(message.getUserId(),message.getPoints(),PointsRecordType.SIGN);
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "learning.points.queue",durable = "true"),
            exchange = @Exchange(name = LEARNING_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = LEARN_SECTION
    ))
    public void listenLearnSectionMessage(Long userId){
        recordService.addPointsRecord(userId,10,PointsRecordType.LEARNING);
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "note.new.points.queue",durable = "true"),
            exchange = @Exchange(name = LEARNING_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = WRITE_NOTE
    ))
    public void listenWriteNoteMessage(Long userId){
        recordService.addPointsRecord(userId,3,PointsRecordType.NOTE);
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "note.gathered.points.queue",durable = "true"),
            exchange = @Exchange(name = LEARNING_EXCHANGE,type = ExchangeTypes.TOPIC),
            key = NOTE_GATHERED
    ))
    public void listenNoteGatheredMessage(Long userId){
        recordService.addPointsRecord(userId,2,PointsRecordType.NOTE);
    }

}
