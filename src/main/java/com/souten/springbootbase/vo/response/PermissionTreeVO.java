package com.souten.springbootbase.vo.response;

import lombok.Data;

import java.util.List;

@Data
public class PermissionTreeVO {
    private List<PermissionModuleVO> modules;
}
