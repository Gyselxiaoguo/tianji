package com.tianji.learning.controller;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.common.domain.query.PageQuery;
import com.tianji.learning.domain.dto.QuestionFormDTO;
import com.tianji.learning.domain.query.QuestionPageQuery;
import com.tianji.learning.domain.vo.QuestionVO;
import com.tianji.learning.service.IInteractionQuestionService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/questions")
@Api("请求问题相关接口")
@RequiredArgsConstructor
public class InteractionQuestionController {
    private final IInteractionQuestionService questionService;

    @PostMapping
    @ApiOperation("新增互动问题")
    public void addQuestion(@Valid @RequestBody QuestionFormDTO formDTO){
        questionService.addQuestion(formDTO);
    }

    @GetMapping("/page")
    @ApiOperation("用户端分页查询问题")
    public PageDTO<QuestionVO> pageQuery(@Valid QuestionPageQuery query){
        return questionService.pageQuery(query);
    }

    @GetMapping("/{id}")
    @ApiOperation("用户根据id查询问题详细")
    public QuestionVO queryDetailById(@PathVariable Long id){
        return questionService.queryById(id);
    }

    @PutMapping("/{id}")
    @ApiOperation("修改问题")
    public void alterQuestion(@PathVariable Long id,@RequestBody QuestionFormDTO formDTO){
        questionService.alterQuestion(id,formDTO);
    }

    @DeleteMapping("/{id}")
    @ApiOperation("删除我的问题")
    public void delete(@PathVariable Long id){
        questionService.deleteQuestion(id);
    }



}
