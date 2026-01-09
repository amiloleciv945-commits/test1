package top.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import top.common.R;
import top.entity.Comment;
import top.service.CommentService;

import javax.servlet.http.HttpSession;
import java.util.List;

@RestController
@RequestMapping("/comment")
@Slf4j
public class CommentController {

    @Autowired
    private CommentService commentService;

    /**
     * 新增评价 (用户端)
     */
    @PostMapping
    public R<String> save(@RequestBody Comment comment, HttpSession session) {
        Long userId = (Long) session.getAttribute("user");
        if (userId == null) {
            return R.error("请先登录");
        }
        comment.setUserId(userId);
        commentService.save(comment);
        return R.success("评价成功");
    }

    /**
     * [修复 500 错误] 根据订单ID查询评价
     * 修改为：查询列表并取第一条，防止数据库有重复数据导致报错
     */
    @GetMapping("/{orderId}")
    public R<Comment> getByOrderId(@PathVariable Long orderId) {
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Comment::getOrderId, orderId);

        // 使用 list() 查询所有可能的评价
        List<Comment> list = commentService.list(queryWrapper);

        // 如果查到了数据，取第一条返回
        if (list != null && list.size() > 0) {
            return R.success(list.get(0));
        }

        // 如果没查到，返回 null
        return R.success(null);
    }

    /**
     * 分页查询
     */
    @GetMapping("/page")
    public R<Page> page(int page, int pageSize) {
        Page<Comment> pageInfo = new Page<>(page, pageSize);
        LambdaQueryWrapper<Comment> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.orderByDesc(Comment::getCreateTime);
        commentService.page(pageInfo, queryWrapper);
        return R.success(pageInfo);
    }
}