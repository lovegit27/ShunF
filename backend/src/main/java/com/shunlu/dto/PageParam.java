package com.shunlu.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class PageParam {
     @Min(value = 0)
     private int pageNum = 0;

     @Max(value = 100)
     private int pageSize = 10;
}
