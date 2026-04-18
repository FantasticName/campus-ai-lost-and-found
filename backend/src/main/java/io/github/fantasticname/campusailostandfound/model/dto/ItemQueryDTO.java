package io.github.fantasticname.campusailostandfound.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 物品查询DTO
 * 
 * @author FantasticName
 */
@Data
public class ItemQueryDTO implements Serializable {

    private Integer type; // 0-丢失，1-拾取

    private String itemName;

    private String location;

    /**
     * 游标 (用于瀑布流分页)
     * 一般传最后一条记录的 create_time 或 id
     */
    private LocalDateTime cursor;

    private Integer size = 10;

    private static final long serialVersionUID = 1L;
}
