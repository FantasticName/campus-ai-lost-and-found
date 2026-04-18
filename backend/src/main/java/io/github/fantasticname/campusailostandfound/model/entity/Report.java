package io.github.fantasticname.campusailostandfound.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 举报实体类
 * 
 * @author FantasticName
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("report")
public class Report extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long itemId;

    private Long userId;

    private String reason;

    /**
     * 状态：0-待审核，1-通过，2-驳回
     */
    private Integer status;

    private static final long serialVersionUID = 1L;
}
