package io.github.fantasticname.campusailostandfound.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论视图VO
 * 
 * @author FantasticName
 */
@Data
public class CommentVO implements Serializable {

    private Long id;

    private Long itemId;

    private Long userId;

    private String userNickname;

    private String userAvatar;

    private String content;

    private Long parentId;

    private List<CommentVO> children;

    private LocalDateTime createTime;

    private static final long serialVersionUID = 1L;
}
