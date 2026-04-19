package io.github.fantasticname.campusailostandfound.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import io.github.fantasticname.campusailostandfound.common.BusinessException;
import io.github.fantasticname.campusailostandfound.common.ErrorCode;
import io.github.fantasticname.campusailostandfound.mapper.CommentMapper;
import io.github.fantasticname.campusailostandfound.model.entity.Comment;
import io.github.fantasticname.campusailostandfound.model.entity.User;
import io.github.fantasticname.campusailostandfound.model.vo.CommentVO;
import io.github.fantasticname.campusailostandfound.service.CommentService;
import io.github.fantasticname.campusailostandfound.service.UserService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 评论服务实现类
 * 
 * @author FantasticName
 */
@Service
@Slf4j
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    @Autowired
    private UserService userService;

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
    @Override
    public long publishComment(Long itemId, Long userId, String content, Long parentId) {
        log.info("发布评论开始: itemId={}, userId={}, parentId={}", itemId, userId, parentId);
        if (itemId == null || StringUtils.isBlank(content)) {
            log.warn("发布评论失败: 物品ID或内容为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "物品ID和评论内容不能为空");
        }
        
        Comment comment = new Comment();
        comment.setItemId(itemId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setParentId(parentId);
        
        boolean saveResult = this.save(comment);
        if (!saveResult) {
            log.error("发布评论失败: 数据库保存失败, itemId={}, userId={}", itemId, userId);
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        log.info("发布评论成功: commentId={}, itemId={}", comment.getId(), itemId);
        return comment.getId();
    }

    /**
     * 获取物品下的所有评论
     *
     * @param itemId 物品ID
     * @return 评论列表视图
     * @author FantasticName
     */
    @Override
    public List<CommentVO> listCommentsByItemId(Long itemId) {
        log.info("查询评论列表开始: itemId={}", itemId);
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Comment::getItemId, itemId)
                .orderByAsc(Comment::getCreateTime);
        
        // 1. 一次性查出一个物品下的所有评论（包括子评论）（平铺）
        List<Comment> comments = this.list(queryWrapper);
        if (comments.isEmpty()) {
            log.info("查询评论列表结束: itemId={}, 评论为空", itemId);
            return new ArrayList<>();
        }
        log.debug("查询到 {} 条原始评论数据, itemId={}", comments.size(), itemId);

        // 1. 转换为VO并填充用户信息
        List<CommentVO> allVOs = comments.stream().map(comment -> {
            CommentVO vo = new CommentVO();
            BeanUtils.copyProperties(comment, vo);
            User user = userService.getById(comment.getUserId());
            if (user != null) {
                vo.setUserNickname(user.getNickname());
                vo.setUserAvatar(user.getAvatar());
            }
            return vo;
        }).collect(Collectors.toList());

        // 2. 构建嵌套结构 (无限嵌套)
        Map<Long, CommentVO> voMap = allVOs.stream().collect(Collectors.toMap(CommentVO::getId, vo -> vo));
        List<CommentVO> rootComments = new ArrayList<>();
        
        for (CommentVO vo : allVOs) {
            if (vo.getParentId() == null || vo.getParentId() == 0) {
                // 没有爹，直接塞进root评论列表
                rootComments.add(vo);
            } else {
                CommentVO parent = voMap.get(vo.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) {
                        parent.setChildren(new ArrayList<>());
                    }
                    parent.getChildren().add(vo);
                }
            }
        }
        /*
        **为什么要这么写？**

        - **传统写法**：先查根评论，再循环遍历去查每个根评论的子评论（**1+N 次查询**）。
        - **高级写法**：一次性 `where item_id = ?` 查出所有评论，然后在 **Java 内存**里用 Map 做映射组装。**只查 1 次数据库**，性能天差地别。
        */
        log.info("查询评论列表成功: itemId={}, 根评论数量={}", itemId, rootComments.size());
        return rootComments;
    }
}
