/* ==========================================================================
 * 自习室 · 订单领域
 * 统一订单状态标签、订单标识与 v2 下单提交，供看板、下单向导与套餐中心复用。
 * 依赖 study-common.js 提供的 api / esc。
 * ========================================================================== */
(function () {
    'use strict';

    /**
     * 订单/业务状态 → 标签样式类。
     * @param {String} text
     * @returns {String} warn / err / ok / pause
     */
    function statusClass(text) {
        const s = String(text || '');
        if (/待签到|待支付|未支付|待付款/.test(s)) return 'warn';
        if (/取消|失败|过期|失效|退款|关闭/.test(s)) return 'err';
        if (/完成|成功|已支付|已签到|在座|使用中|生效|可用/.test(s)) return 'ok';
        return 'pause';
    }

    /**
     * 状态标签 HTML；空状态返回空串。
     * @param {String} text
     * @returns {String}
     */
    function statusTag(text) {
        if (text === null || text === undefined || text === '') return '';
        const label = String(text);
        return '<span class="tag ' + statusClass(label) + '">' + esc(label) + '</span>';
    }

    /**
     * 统一收集订单可比较标识。
     * @param {Object} order
     * @returns {Array<String>}
     */
    function identifiers(order) {
        if (!order) return [];
        return [order.id, order.userOrderId, order.orderId, order.orderNumber]
            .filter(v => v !== null && v !== undefined && v !== '')
            .map(v => String(v));
    }

    /**
     * 提交套餐下单（/mp/buy/v2/package/confirm 对应的后台接口）。
     * @param {{packageId:Number|String, venueId:Number|String, purchaseNum:Number|String,
     *          packageType?:Number|String, packageName?:String}} opts
     * @returns {Promise<Object>} 订单信息
     */
    function create(opts) {
        const options = opts || {};
        const body = {
            packageId: Number(options.packageId),
            venueId: Number(options.venueId),
            purchaseNum: Number(options.purchaseNum)
        };
        const packageType = options.packageType;
        if (packageType !== null && packageType !== undefined && packageType !== '') {
            body.packageType = Number(packageType);
        }
        if (options.packageName) body.packageName = options.packageName;
        return api('order/v2/confirm', {method: 'POST', body}).then(order => {
            if (!order) throw new Error('下单接口未返回订单信息');
            return order;
        });
    }

    window.StudyOrder = {
        statusClass: statusClass,
        statusTag: statusTag,
        identifiers: identifiers,
        create: create
    };
})();
