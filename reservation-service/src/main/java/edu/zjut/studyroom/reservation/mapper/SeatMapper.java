package edu.zjut.studyroom.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.zjut.studyroom.reservation.entity.Seat;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SeatMapper extends BaseMapper<Seat> {
}
