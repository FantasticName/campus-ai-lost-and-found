package io.github.fantasticname.campusailostandfound.model.dto;

import lombok.Data;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.springframework.format.annotation.DateTimeFormat;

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

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;

    /**
     * 游标 (用于瀑布流分页)
     * 一般传最后一条记录的 create_time 或 id
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime cursor;

    private Integer size = 10;

    @Override
    public String toString() {
        // 使用 Commons Lang3 的反射构建器，确保所有字段参与且顺序固定
        return ToStringBuilder.reflectionToString(this, ToStringStyle.SHORT_PREFIX_STYLE);
    }

    private static final long serialVersionUID = 1L;
}
