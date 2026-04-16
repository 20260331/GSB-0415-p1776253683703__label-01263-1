package com.dormitory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dormitory.dto.RoomQueryDTO;
import com.dormitory.entity.Room;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RoomMapper extends BaseMapper<Room> {
    IPage<Room> selectRoomPage(Page<Room> page, @Param("query") RoomQueryDTO query);

    Room selectRoomDetail(@Param("id") Long id);

    List<Room> selectRoomForExport(@Param("query") RoomQueryDTO query, @Param("ids") List<Long> ids);

    List<Room> selectAvailableRooms(@Param("campusId") Long campusId, @Param("roomType") Integer roomType);
}
