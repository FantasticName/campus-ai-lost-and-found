package io.github.fantasticname.campusailostandfound.service;

import com.baomidou.mybatisplus.extension.service.IService;
import io.github.fantasticname.campusailostandfound.model.entity.Comment;
import io.github.fantasticname.campusailostandfound.model.vo.CommentVO;

import java.util.List;

/**
 * 评论服务接口
 * 
 * @author FantasticName
 */
public interface CommentService extends IService<Comment> {

    /**
     * 发表评论
     *
     * @param itemId   物品ID
     * @param userId   用户ID
     * @param content  评论内容
     * @param parentId 父评论ID（可选）
     * @return 评论ID
     * @author FantasticName
     */
    long publishComment(Long itemId, Long userId, String content, Long parentId);

    /**
     * 获取物品下的所有评论
     *
     * @param itemId 物品ID
     * @return 评论列表视图
     * @author FantasticName
     */
    List<CommentVO> listCommentsByItemId(Long itemId);
}
