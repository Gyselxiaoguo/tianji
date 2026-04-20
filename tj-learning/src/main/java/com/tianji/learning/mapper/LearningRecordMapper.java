package com.tianji.learning.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.tianji.api.dto.IdAndNumDTO;
import com.tianji.learning.domain.po.LearningLesson;
import com.tianji.learning.domain.po.LearningRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface LearningRecordMapper extends BaseMapper<LearningRecord> {

    /*@Select(("select lesson_id id,count(*) num from learning_record " +
            "where user_id=#{userId} " +
            "and finish_time>#{beginTime} " +
            "and finish_time<#{endTime} " +
            "group by lesson_id"))*/
    List<IdAndNumDTO> countLearnedSection(@Param("userId") Long userId,
                                          @Param("beginTime") LocalDateTime beginTime,
                                          @Param("endTime") LocalDateTime endTime);
}
