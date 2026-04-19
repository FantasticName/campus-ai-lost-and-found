package io.github.fantasticname.campusailostandfound.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

/**
 * 失物招领信息实体类
 * 
 * @author FantasticName
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("item")
public class Item extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /**
     * 类型：0-丢失，1-拾取
     */
    private Integer type;

    private String itemName;

    private String location;

    private LocalDateTime time;

    private String description;

    /**
     * 图片列表 (JSON 存储)
     */
    private String images;

    private String aiDescription;

    private String aiCategory;

    /**
     * AI识别特征 (JSON 存储)
     */
    private String aiFeatures;

    /**
     * 状态：0-进行中，1-已找回/归还，2-已结束
     */
    private Integer status;

    private Integer isTop;

    private LocalDateTime topExpireTime;

    /**
     * 置顶申请状态：0-未申请，1-申请中，2-已通过，3-已驳回
     */
    private Integer topApplyStatus;

    private String topApplyReason;

    private static final long serialVersionUID = 1L;
}
