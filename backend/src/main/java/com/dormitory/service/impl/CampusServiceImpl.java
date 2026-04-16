package com.dormitory.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dormitory.entity.Campus;
import com.dormitory.exception.BusinessException;
import com.dormitory.mapper.CampusMapper;
import com.dormitory.service.CampusService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@Service
public class CampusServiceImpl implements CampusService {

    @Resource
    private CampusMapper campusMapper;

    @Override
    public List<Campus> list() {
        return campusMapper.selectList(
                new LambdaQueryWrapper<Campus>().orderByAsc(Campus::getId));
    }

    @Override
    public void add(Campus campus) {
        Long count = campusMapper.selectCount(
                new LambdaQueryWrapper<Campus>()
                        .eq(Campus::getCampusCode, campus.getCampusCode()));
        if (count > 0) {
            throw new BusinessException("校区编号已存在");
        }
        count = campusMapper.selectCount(
                new LambdaQueryWrapper<Campus>()
                        .eq(Campus::getCampusName, campus.getCampusName()));
        if (count > 0) {
            throw new BusinessException("校区名称已存在");
        }
        campusMapper.insert(campus);
        log.info("新增校区: {}", campus.getCampusName());
    }
}
