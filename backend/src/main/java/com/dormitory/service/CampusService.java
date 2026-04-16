package com.dormitory.service;

import com.dormitory.entity.Campus;

import java.util.List;

public interface CampusService {

    List<Campus> list();

    void add(Campus campus);
}
