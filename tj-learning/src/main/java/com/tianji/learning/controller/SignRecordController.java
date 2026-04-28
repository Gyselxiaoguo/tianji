package com.tianji.learning.controller;

import com.tianji.learning.domain.vo.SignResultVO;
import com.tianji.learning.service.ISignRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/sign-records")
@Api("签到相关接口")
public class SignRecordController {
    private final ISignRecordService signService;

    @PostMapping
    @ApiOperation("签到")
    public SignResultVO sign(){
        return signService.sign();
    }

    @GetMapping
    @ApiOperation("查询签到记录")
    public List<Integer> querySignRecord(){
        return signService.querySignRecord();
    }
}
