package com.tianji.learning.utils;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.DelayQueue;

@Slf4j
class DelayTaskTest {
    @SneakyThrows
    @Test
    void testDelayQueue(){
        //1.延时队列初始化
        DelayQueue<DelayTask<String>> queue = new DelayQueue<>();
        //2.添加任务
        queue.add(new DelayTask<>("任务3", Duration.ofSeconds(3)));
        queue.add(new DelayTask<>("任务2", Duration.ofSeconds(2)));
        queue.add(new DelayTask<>("任务1", Duration.ofSeconds(1)));
        //3.执行
        while (true){
            DelayTask<String> task = queue.take();
            log.info("开始执行{}",task.getData());
        }
    }
    @Test
    void testDayOfMouth(){
        LocalDateTime now = LocalDateTime.now();
        int day = now.getDayOfMonth();
        System.out.println(day);
    }
}