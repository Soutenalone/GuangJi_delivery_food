package com.souten.springbootbase.vo.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AiFaqEditVO extends AiFaqAddVO {

    private Long id;

    private Integer version;
}
