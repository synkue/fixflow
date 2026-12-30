package com.fixflow.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MenuTreeVO {
    private Long id;
    private Long parentId;
    private String name;
    private String path;
    private String component;
    private String perms;
    private String type;
    private String icon;
    private Integer sort;
    private Integer visible;
    private List<MenuTreeVO> children = new ArrayList<>();
}
