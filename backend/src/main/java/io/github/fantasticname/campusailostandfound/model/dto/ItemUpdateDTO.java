package io.github.fantasticname.campusailostandfound.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 物品更新请求
 * 
 * @author FantasticName
 */
@Data
public class ItemUpdateDTO implements Serializable {

    private String itemName;

    private String location;

    private LocalDateTime time;

    private String description;

    private List<String> images;

    /**
     * 类型：0-丢失，1-拾取
     */
    private Integer type;

    private static final long serialVersionUID = 1L;
}
