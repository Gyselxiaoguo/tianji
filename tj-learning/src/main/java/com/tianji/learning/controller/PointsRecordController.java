package com.tianji.learning.controller;

import com.tianji.learning.domain.vo.PointsStatisticsVO;
import com.tianji.learning.service.IPointsRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Api("积分记录相关接口")
@RequestMapping("/points")
public class PointsRecordController {
    private final IPointsRecordService recordService;
    @GetMapping("/today")
    @ApiOperation("查询今日积分情况")
    public List<PointsStatisticsVO> queryTodayPoints(){
        return recordService.qyeryTodayPoints();
    }
}
