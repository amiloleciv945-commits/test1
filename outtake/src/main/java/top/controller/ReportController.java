package top.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import top.common.R;
import top.entity.Orders;
import top.mapper.OrderDetailMapper;
import top.service.OrdersService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/report")
@Slf4j
public class ReportController {

    @Autowired
    private OrdersService ordersService;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    /**
     * 获取数据驾驶舱的统计数据 (纯净真实数据版)
     */
    @GetMapping("/dashboard")
    public R<Map<String, Object>> dashboard() {
        Map<String, Object> resultMap = new HashMap<>();

        // 1. 锁定“今天”的时间范围 (00:00:00 ~ 23:59:59)
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        // 2. 统计今日订单数 (只要是今天下单的都算，不管状态)
        LambdaQueryWrapper<Orders> orderCountWrapper = new LambdaQueryWrapper<>();
        orderCountWrapper.between(Orders::getOrderTime, todayStart, todayEnd);
        int todayOrderCount = ordersService.count(orderCountWrapper);

        // 3. 统计今日营业额 (必须是：今天的订单 + 状态为4已完成)
        LambdaQueryWrapper<Orders> amountWrapper = new LambdaQueryWrapper<>();
        amountWrapper.between(Orders::getOrderTime, todayStart, todayEnd);
        amountWrapper.eq(Orders::getStatus, 4); // 严谨：只有“已完成”才算营收
        List<Orders> finishedOrders = ordersService.list(amountWrapper);

        BigDecimal todayRevenue = BigDecimal.ZERO;
        for (Orders order : finishedOrders) {
            if (order.getAmount() != null) {
                todayRevenue = todayRevenue.add(order.getAmount());
            }
        }

        // 4. 获取热销 Top 10
        List<Map<String, Object>> top10List = orderDetailMapper.getTop10();
        if (top10List == null) {
            top10List = new ArrayList<>();
        }

        // 5. 封装结果
        resultMap.put("todayOrderCount", todayOrderCount);
        resultMap.put("todayRevenue", todayRevenue);
        resultMap.put("top10", top10List);

        log.info("今日数据统计: 订单数={}, 营业额={}", todayOrderCount, todayRevenue);

        return R.success(resultMap);
    }
}