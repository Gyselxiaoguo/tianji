package com.tianji.learning.controller;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.query.QuestionAdminPageQuery;
import com.tianji.learning.domain.vo.QuestionAdminVO;
import com.tianji.learning.service.IInteractionQuestionService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/admin/questions")
@Api(tags = "管理端请求问题相关接口")
@RequiredArgsConstructor
public class InteractionQuestionAdminController {
    private final IInteractionQuestionService questionService;

    @GetMapping("/page")
    @ApiOperation("管理端分页查询问题")
    public PageDTO<QuestionAdminVO> adminPageQuery(@Valid QuestionAdminPageQuery query){
        return questionService.adminPageQuery(query);
    }

    @PutMapping("/{id}/hidden/{hidden}")
    @ApiOperation("管理端隐藏或显示问题")
    public void adminShowOrHidden(@PathVariable Long id,@PathVariable Boolean hidden){
        questionService.adminShowOrHidden(id,hidden);
    }

    @GetMapping("/{id}")
    @ApiOperation("管理端根据id查询问题详情")
    public QuestionAdminVO adminQueryById(@PathVariable Long id){
        return questionService.adminQueryById(id);
    }


}
