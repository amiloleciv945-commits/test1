package top.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import top.common.BaseContext;
import top.common.R;
import top.dto.OrderStatusDto;
import top.entity.OrderDetail;
import top.entity.Orders;
import top.entity.ShoppingCart;
import top.service.OrderDetailService;
import top.service.OrdersService;
import top.service.ShoppingCartService;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单管理
 */
@Slf4j
@RestController
@RequestMapping("/order")
public class OrderController {

    @Autowired
    private OrdersService ordersService;

    // 注入订单明细服务 (用于再来一单)
    @Autowired
    private OrderDetailService orderDetailService;

    // 注入购物车服务 (用于再来一单)
    @Autowired
    private ShoppingCartService shoppingCartService;

    /**
     * 用户下单
     */
    @PostMapping("/submit")
    public R<String> submitOrder(@RequestBody Orders orders) {
        log.info("订单提交：{}", orders);
        return ordersService.submitOrder(orders);
    }

    /**
     * 订单分页查询
     */
    @GetMapping("/page")
    public R<Page<Orders>> page(
            int page,
            int pageSize,
            String number,
            @DateTimeFormat(pattern = "yyyy-mm-dd HH:mm:ss") Date beginTime,
            @DateTimeFormat(pattern = "yyyy-mm-dd HH:mm:ss") Date endTime) {

        log.info("订单分页查询：page={}, pageSize={}", page, pageSize);
        Page<Orders> ordersPage = ordersService.pageOrders(page, pageSize, number, beginTime, endTime);
        return R.success(ordersPage);
    }

    /**
     * 修改订单状态
     */
    @PostMapping("/changeStatus")
    public R<String> changeOrder(@RequestBody OrderStatusDto orderStatusDto) {
        log.info("修改订单状态: id={}, status={}", orderStatusDto.getId(), orderStatusDto.getStatus());
        Orders orders = ordersService.getById(orderStatusDto.getId());
        if (orders != null) {
            orders.setStatus(orderStatusDto.getStatus());
            ordersService.updateById(orders);
            return R.success("操作成功");
        }
        return R.error("订单不存在");
    }

    /**
     * [修复 404] 再来一单
     * 将历史订单的菜品重新加入购物车
     */
    @PostMapping("/again")
    public R<String> again(@RequestBody Map<String, String> map) {
        // 1. 获取订单ID
        String ids = map.get("id");
        long id = Long.parseLong(ids);

        // 2. 根据订单ID查询订单明细
        LambdaQueryWrapper<OrderDetail> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OrderDetail::getOrderId, id);
        List<OrderDetail> detailList = orderDetailService.list(queryWrapper);

        // 3. 清空当前用户原本的购物车
        Long userId = BaseContext.getCurrentId();
        LambdaQueryWrapper<ShoppingCart> cartWrapper = new LambdaQueryWrapper<>();
        cartWrapper.eq(ShoppingCart::getUserId, userId);
        shoppingCartService.remove(cartWrapper);

        // 4. 将订单明细转换为购物车对象
        List<ShoppingCart> shoppingCartList = detailList.stream().map((item) -> {
            ShoppingCart shoppingCart = new ShoppingCart();
            shoppingCart.setUserId(userId);
            shoppingCart.setImage(item.getImage());
            shoppingCart.setDishId(item.getDishId());
            shoppingCart.setSetmealId(item.getSetmealId());
            shoppingCart.setName(item.getName());
            shoppingCart.setDishFlavor(item.getDishFlavor());
            shoppingCart.setNumber(item.getNumber());
            shoppingCart.setAmount(item.getAmount());
            shoppingCart.setCreateTime(java.time.LocalDateTime.now());
            return shoppingCart;
        }).collect(Collectors.toList());

        // 5. 批量保存到购物车
        shoppingCartService.saveBatch(shoppingCartList);

        return R.success("再来一单成功");
    }
}