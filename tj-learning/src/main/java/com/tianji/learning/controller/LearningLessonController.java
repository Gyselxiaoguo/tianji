package com.tianji.learning.controller;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.learning.domain.dto.LearningPlanDTO;
import com.tianji.learning.domain.vo.LearningLessonVO;
import com.tianji.learning.domain.vo.LearningPlanPageVO;
import com.tianji.learning.domain.vo.LearningPlanVO;
import com.tianji.learning.service.ILearningLessonService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.models.auth.In;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/lessons")
@RequiredArgsConstructor
@Api("课程相关接口")
public class LearningLessonController {
    private final ILearningLessonService learningLessonService;

    @GetMapping("/page")
    @ApiOperation("查询我的课程")
    public PageDTO<LearningLessonVO> queryMyLesson(PageQuery query){
        return learningLessonService.queryMyLesson(query);
    }

    @GetMapping("/now")
    @ApiOperation("查询最近一次正在学习的课程")
    public LearningLessonVO queryLessonResently(){
        return learningLessonService.queryLessonResently();
    }

    @DeleteMapping("/{courseId}")
    @ApiOperation("删除课表中课程")
    public void deleteMyCourse(@PathVariable Long courseId){
        learningLessonService.deleteCourse(courseId);
    }

    @GetMapping("/{courseId}/valid")
    @ApiOperation("检查课程是否有效")
    public Long isLessonVaild(@PathVariable Long courseId){
        return learningLessonService.isLessonVaild(courseId);
    }

    @GetMapping("/{courseId}")
    @ApiOperation("查询用户课表中指定课程状态")
    public LearningLessonVO queryLessonStatus(@PathVariable Long courseId){
        return learningLessonService.queryLessonStatus(courseId);
    }

    @GetMapping("/{courseId}/count")
    @ApiOperation("统计课程的学习人数")
    public Integer countLearnNum(@PathVariable Long courseId){
        return learningLessonService.countNum(courseId);
    }

    @PostMapping("/plans")
    @ApiOperation("创建学习计划")
    public void createPlan(@Valid @RequestBody LearningPlanDTO planDTO){
        learningLessonService.createPlan(planDTO);
    }
    @GetMapping("/plans")
    @ApiOperation("查询学习计划")
    public LearningPlanPageVO getPlan(PageQuery query){
        return learningLessonService.queryPlan(query);
    }
}
