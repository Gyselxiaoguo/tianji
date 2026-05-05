package com.tianji.learning.handler;

import com.tianji.common.utils.CollUtils;
import com.tianji.learning.domain.po.PointsBoard;
import com.tianji.learning.domain.po.PointsBoardSeason;
import com.tianji.learning.service.IPointsBoardSeasonService;
import com.tianji.learning.service.IPointsBoardService;
import com.tianji.learning.utils.TableInfoContext;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static com.tianji.learning.constants.RedisConstants.CREATE_SEASON_POINTS_TABLE_KEY_PREFIX;

@Component
@RequiredArgsConstructor
public class PointsBoardPersistentHandler {
    private final IPointsBoardSeasonService seasonService;
    private final IPointsBoardService pointsBoardService;
    private final StringRedisTemplate redisTemplate;

    @XxlJob("createTableJob")
    public void createPointsBoardTableOfLastSeason(){
        //1.获取上个月的时间
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime time = now.minusMonths(1);
        //2.查询上个月赛季id
        Long seasonId=seasonService.queryLastSeasonId(time);
        //3.创建表
        pointsBoardService.createTableBySeasonId(seasonId);
    }

    @XxlJob("savePointsBoard2DB")
    public void savePointsBoard2DB(){
        //1.获取上个月的时间
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime time = now.minusMonths(1);
        //2.计算动态表名
        Long seasonId=seasonService.queryLastSeasonId(time);
        TableInfoContext.setInfo(CREATE_SEASON_POINTS_TABLE_KEY_PREFIX+seasonId);
        //3.查询上个月榜单
        String yearAndMouth = time.format(DateTimeFormatter.ofPattern("yyyyMM"));
        String key="board:"+yearAndMouth;
        int index = XxlJobHelper.getShardIndex();
        int total = XxlJobHelper.getShardTotal();
        int pageNo=index+1;
        int pageSize=1000;
        while (true){
            List<PointsBoard> pointsBoards = pointsBoardService.getCurrentPointsBoard(key, pageNo, pageSize);
            if (CollUtils.isEmpty(pointsBoards)){
                break;
            }
            //4.存入数据库
            pointsBoards.forEach(
                    b -> {
                        b.setId(b.getRank().longValue());
                        b.setRank(null);
                    }
            );
            pointsBoardService.saveBatch(pointsBoards);
            //5.翻页
            pageNo+=total;
        }
        TableInfoContext.removeInfo();
    }

    @XxlJob("clearPointsBoardFromRedis")
    public void clearPointsBoardFromRedis(){
        //1.获取上个月的时间
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime time = now.minusMonths(1);
        //2.key
        String yearAndMouth = time.format(DateTimeFormatter.ofPattern("yyyyMM"));
        String key="board:"+yearAndMouth;
        //3.删除redis数据--异步
        redisTemplate.unlink(key);
    }

}
