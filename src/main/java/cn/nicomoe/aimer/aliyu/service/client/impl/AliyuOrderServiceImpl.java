package cn.nicomoe.aimer.aliyu.service.client.impl;

import cn.nicomoe.aimer.aliyu.client.http.v1.AliyuOrderClient;
import cn.nicomoe.aimer.aliyu.model.dto.AliyuClientResult;
import cn.nicomoe.aimer.aliyu.model.dto.OrderApplyRefundReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.OrderCalculateRefundAmountRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.OrderCancelOrderReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.OrderDelOrderReqDTO;
import cn.nicomoe.aimer.aliyu.model.dto.OrderDetailRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.OrderListRespDTO;
import cn.nicomoe.aimer.aliyu.model.dto.OrderRefundConfirmReqDTO;
import cn.nicomoe.aimer.aliyu.service.client.AliyuOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Objects;

/**
 * 阿里鱼订单域服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AliyuOrderServiceImpl implements AliyuOrderService {

    private final AliyuOrderClient orderClient;

    @Override
    public OrderListRespDTO queryOrderList(Integer pageIndex, Integer pageSize, String orderListType, Boolean needCount) {
        try {
            AliyuClientResult<OrderListRespDTO> result = orderClient.queryOrderList(pageIndex, pageSize, orderListType, needCount);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public OrderDetailRespDTO queryOrderDetail(String orderToken, Boolean isNewUI) {
        try {
            AliyuClientResult<OrderDetailRespDTO> result = orderClient.queryOrderDetail(orderToken, isNewUI);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public OrderDetailRespDTO queryOrderDetailNew(String orderToken) {
        try {
            AliyuClientResult<OrderDetailRespDTO> result = orderClient.queryOrderDetailNew(orderToken);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public OrderCalculateRefundAmountRespDTO calculateRefundAmount(String orderToken) {
        try {
            AliyuClientResult<OrderCalculateRefundAmountRespDTO> result = orderClient.calculateRefundAmount(orderToken);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public Boolean ticketDiscountReceive(String ticketId) {
        try {
            AliyuClientResult<Boolean> result = orderClient.ticketDiscountReceive(ticketId);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public Boolean cancelOrder(OrderCancelOrderReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = orderClient.cancelOrder(form);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public Boolean delOrder(OrderDelOrderReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = orderClient.delOrder(form);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public Boolean applyRefund(OrderApplyRefundReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = orderClient.applyRefund(form);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public Boolean orderRefundConfirm(OrderRefundConfirmReqDTO form) {
        try {
            AliyuClientResult<Boolean> result = orderClient.orderRefundConfirm(form);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }

    @Override
    public Boolean restTickets(Map<String, Object> form) {
        try {
            AliyuClientResult<Boolean> result = orderClient.restTickets(form);
            if (Objects.isNull(result)) {
                return null;
            }
            return result.getData();
        } catch (Exception e) {
            log.warn("调用上游客户端接口失败", e);
            return null;
        }
    }
}
