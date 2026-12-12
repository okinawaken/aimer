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
     * 订单卡片：凭证详情、看板与 AI 助手共用同一套字段与金额格式。
     * @param {Object} order
     * @param {{className?:String}} [opts]
     * @returns {String}
     */
    function cardHtml(order, opts) {
        const o = order || {};
        const options = opts || {};
        const className = options.className || 'pkg-card';
        return '<article class="' + esc(className) + '">'
            + '<div class="pkg-head">'
            + '<div class="pkg-name">' + esc(dash(o.packageName)) + '</div>'
            + statusTag(o.payStateStr)
            + '</div>'
            + '<div class="order-meta">'
            + '<div><span class="k">实付金额</span><span class="v order-money">'
            + esc(StudyFormat.money(o.payRealMoney)) + '</span></div>'
            + '<div><span class="k">应付金额</span><span class="v">'
            + esc(StudyFormat.money(o.payPrice)) + '</span></div>'
            + '<div><span class="k">优惠金额</span><span class="v">'
            + esc(StudyFormat.money(o.discountPrice)) + '</span></div>'
            + '<div><span class="k">套餐规格</span><span class="v">' + esc(dash(o.buyTimeStr)) + '</span></div>'
            + '<div><span class="k">支付方式</span><span class="v">' + esc(dash(o.payTypeStr)) + '</span></div>'
            + '<div><span class="k">下单时间</span><span class="v">' + esc(dash(o.createTimeStr)) + '</span></div>'
            + '<div><span class="k">支付时间</span><span class="v">' + esc(dash(o.payTimeStr)) + '</span></div>'
            + '</div>'
            + '<div class="pkg-order">'
            + '<span class="k">订单号</span>'
            + '<span class="v mono">' + esc(dash(o.orderNumber)) + '</span>'
            + '</div>'
            + '</article>';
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
        cardHtml: cardHtml,
        create: create
    };
})();
