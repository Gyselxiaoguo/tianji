package com.tianji.learning.controller;

import com.tianji.learning.domain.query.PointsBoardQuery;
import com.tianji.learning.domain.vo.PointsBoardVO;
import com.tianji.learning.service.IPointsBoardService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/boards")
@Api("排行榜相关接口")
public class PointsBoardController {
    private final IPointsBoardService boardService;

    @GetMapping
    @ApiOperation("查询学霸积分榜")
    public PointsBoardVO queryPointsBoardBySeason(PointsBoardQuery query){
        return boardService.queryPointsBoardBySeason(query);
    }

}
