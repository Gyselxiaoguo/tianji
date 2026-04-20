package com.tianji.learning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tianji.api.dto.IdAndNumDTO;
import com.tianji.learning.domain.po.LearningLesson;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface LearningLessonMapper extends BaseMapper<LearningLesson> {
    /*@Select("select sum(week_freq) from learning_lesson " +
            "where user_id=#{userId} " +
            "and status in (0,1) " +
            "and plan_status = 1")*/
    Integer getPlanCount(@Param("userId") Long userId);


}
