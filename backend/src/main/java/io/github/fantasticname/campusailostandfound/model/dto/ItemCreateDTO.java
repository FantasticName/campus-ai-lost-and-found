package io.github.fantasticname.campusailostandfound.model.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 物品发布DTO
 * 
 * @author FantasticName
 */
@Data
public class ItemCreateDTO implements Serializable {

    private Integer type; // 0-丢失，1-拾取

    private String itemName;

    private String location;

    private LocalDateTime time;

    private String description;

    private List<String> images;

    private static final long serialVersionUID = 1L;
}
