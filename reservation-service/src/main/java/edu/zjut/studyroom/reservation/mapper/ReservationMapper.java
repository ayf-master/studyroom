package edu.zjut.studyroom.reservation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import edu.zjut.studyroom.reservation.entity.Reservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ReservationMapper extends BaseMapper<Reservation> {
    @Select("SELECT * FROM reservation WHERE id = #{id} FOR UPDATE")
    Reservation selectByIdForUpdate(@Param("id") Long id);
}
