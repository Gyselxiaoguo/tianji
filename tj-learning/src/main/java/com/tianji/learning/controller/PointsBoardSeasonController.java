package com.tianji.learning.controller;


import com.tianji.learning.domain.vo.PointsBoardSeasonVO;
import com.tianji.learning.service.IPointsBoardSeasonService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/boards/seasons")
@Api("赛季相关接口")
public class PointsBoardSeasonController {
    private final IPointsBoardSeasonService seasonService;


    @GetMapping("/list")
    @ApiOperation("查询赛季列表功能")
    public List<PointsBoardSeasonVO> list(){
        return seasonService.seasonList();
    }

}
