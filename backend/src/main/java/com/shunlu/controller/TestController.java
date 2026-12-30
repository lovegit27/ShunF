package com.shunlu.controller;

import com.shunlu.dto.Employee;
import com.shunlu.dto.PageParam;
import com.shunlu.service.Testservice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequestMapping("/test")
@Slf4j
@RestController
public class TestController {

    private final Testservice testservice;

    public TestController(Testservice testservice) {
        this.testservice = testservice;
    }

    @GetMapping("/pageQuery")
    public List<Employee> query(@RequestBody PageParam pageParam){

        List<Employee> listResult = testservice.pageQuery(pageParam);

        return listResult;
    }
}
