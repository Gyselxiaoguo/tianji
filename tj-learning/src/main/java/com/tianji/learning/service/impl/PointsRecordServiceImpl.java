package com.tianji.learning.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ser.Serializers;
import com.tianji.common.utils.CollUtils;
import com.tianji.common.utils.DateUtils;
import com.tianji.common.utils.UserContext;
import com.tianji.learning.domain.po.PointsRecord;
import com.tianji.learning.domain.vo.PointsStatisticsVO;
import com.tianji.learning.enums.PointsRecordType;
import com.tianji.learning.mapper.PointsRecordMapper;
import com.tianji.learning.service.IPointsBoardService;
import com.tianji.learning.service.IPointsRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collector;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PointsRecordServiceImpl extends ServiceImpl<PointsRecordMapper, PointsRecord> implements IPointsRecordService {
    @Override
    public void addPointsRecord(Long userId, int points, PointsRecordType type) {
        /*PointsRecord record = new PointsRecord();
        record.setUserId(userId);
        record.setPoints(points);
        record.setType(type);
        LocalDateTime now = LocalDateTime.now();
        record.setCreateTime(now);
        //1.判断该类型是否有上限
        if(type.getMaxPoints()==0){
            save(record);
        }
        //2.有，查询今日已得积分
        LocalDateTime dayStartTime = DateUtils.getDayStartTime(now);
        LocalDateTime dayEndTime = DateUtils.getDayEndTime(now);
        List<PointsRecord> pointsList = query()
                .eq("user_id", userId)
                .eq("type",type)
                .between("create_time", dayStartTime, dayEndTime)
                .list();
        int gainedOfDay = pointsList.stream().mapToInt(PointsRecord::getPoints).sum();
        //3.是否超过上限
        if(points+gainedOfDay<=type.getMaxPoints()){
            //4.没有，保存
            save(record);
        }
        //5.超过，还可存入的值写入
        record.setPoints(type.getMaxPoints()-gainedOfDay);
        save(record);*/

        PointsRecord record = new PointsRecord();
        record.setUserId(userId);
        record.setPoints(points);
        record.setType(type);
        LocalDateTime now = LocalDateTime.now();
        record.setCreateTime(now);
        //1.判断该类型是否有上限
        if(type.getMaxPoints()>0){
            //1.1.有，查询今日已得积分
            LocalDateTime dayStartTime = DateUtils.getDayStartTime(now);
            LocalDateTime dayEndTime = DateUtils.getDayEndTime(now);
            List<PointsRecord> pointsList = query()
                    .eq("user_id", userId)
                    .eq("type",type)
                    .between("create_time", dayStartTime, dayEndTime)
                    .list();
            int gainedOfDay = pointsList.stream().mapToInt(PointsRecord::getPoints).sum();
            //1.2.是否超过上限
            if(points+gainedOfDay>type.getMaxPoints()){
                //.超过，还可存入的值写入
                record.setPoints(type.getMaxPoints()-gainedOfDay);
                save(record);
            }
        }
        //2.没上限，直接存
        save(record);
    }

    @Override
    public List<PointsStatisticsVO> qyeryTodayPoints() {
        Long userId = UserContext.getUser();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dayStartTime = DateUtils.getDayStartTime(now);
        LocalDateTime dayEndTime = DateUtils.getDayEndTime(now);
        //1.构建查询条件
        QueryWrapper<PointsRecord> wrapper = new QueryWrapper<PointsRecord>()
                .eq("user_id", userId)
                .between("create_time", dayStartTime, dayEndTime);
        //2.查询类型及其几日得分
        List<PointsRecord> list=getBaseMapper().queryUserPointsByDate(wrapper);

        if(CollUtils.isEmpty(list)){
            return CollUtils.emptyList();
        }
        List<PointsStatisticsVO> vos=new ArrayList<>();
        for (PointsRecord record : list) {
            PointsStatisticsVO vo = new PointsStatisticsVO();
            vo.setType(record.getType().getDesc());
            vo.setPoints(record.getPoints());
            vo.setMaxPoints(record.getType().getMaxPoints());
            vos.add(vo);
        }
        return vos;
    }
}
