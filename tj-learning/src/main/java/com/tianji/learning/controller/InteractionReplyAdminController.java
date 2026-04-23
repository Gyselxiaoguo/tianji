package com.tianji.learning.controller;

import com.tianji.common.domain.dto.PageDTO;
import com.tianji.learning.domain.dto.ReplyDTO;
import com.tianji.learning.domain.query.ReplyPageQuery;
import com.tianji.learning.domain.vo.ReplyVO;
import com.tianji.learning.service.IInteractionReplyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/replies")
@Api("回答或评论相关接口")
@RequiredArgsConstructor
public class InteractionReplyAdminController {
    private final IInteractionReplyService replyService;


    @GetMapping("/page")
    @ApiOperation("管理端分页查询回答或评论列表")
    public PageDTO<ReplyVO> replyAdminPageQuery(ReplyPageQuery query){
        return replyService.replyAdminPageQuery(query);
    }

    @PutMapping("/{id}/hidden/{hidden}")
    @ApiOperation("管理端隐藏或显示评论")
    public void adminShowOrHidden(@PathVariable Long id,@PathVariable Boolean hidden){
        replyService.adminShowOrHidden(id,hidden);
    }
}
