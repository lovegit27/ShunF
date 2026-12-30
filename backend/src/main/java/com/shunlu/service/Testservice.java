package com.shunlu.service;

import com.shunlu.dto.Employee;
import com.shunlu.dto.PageParam;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class Testservice {
    public List<Employee> pageQuery(PageParam pageParam) {

        int pageSize = pageParam.getPageSize();
        int pageNum = pageParam.getPageNum();


    }
}
