package com.shunlu.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    private String empName;

    private Integer gender;

    private Integer age;

    private String phone;
}