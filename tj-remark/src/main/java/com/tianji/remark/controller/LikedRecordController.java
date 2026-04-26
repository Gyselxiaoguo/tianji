package com.tianji.remark.controller;

import com.tianji.remark.domain.dto.LikeRecordFormDTO;
import com.tianji.remark.service.ILikedRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@Slf4j
@Api("点赞相关接口")
@RequiredArgsConstructor
@RequestMapping("/likes")
public class LikedRecordController {
    private final ILikedRecordService likedService;

    @ApiOperation("点赞/取消")
    @PostMapping
    public void isLiked(@Valid @RequestBody LikeRecordFormDTO likedDto){
        likedService.isLiked(likedDto);
    }

    @GetMapping("/list")
    @ApiOperation("查询点赞状态")
    public Set<Long> queryLikeStatus(@RequestParam("bizIds") List<Long> bizIds){
        return likedService.queryLikeStatus(bizIds);
    }
}
