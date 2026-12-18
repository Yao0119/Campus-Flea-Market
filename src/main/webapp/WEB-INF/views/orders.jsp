<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="我的订单"/>
<c:set var="navPage" value="orders"/>
<%@ include file="fragments/head.jspf" %>
<div class="page-heading">
    <h1>我的订单</h1>
    <p>卖家接单后，买家在完成线下面交时确认成交。</p>
</div>
<nav class="jump-links" aria-label="订单分组">
    <a href="#buy-orders">买到的商品 <span>${fn:length(buyOrders)}</span></a>
    <a href="#sell-orders">卖出的商品 <span>${fn:length(sellOrders)}</span></a>
</nav>
<div class="order-sections">
    <section class="surface" id="buy-orders" aria-labelledby="buy-heading">
        <div class="section-heading"><h2 id="buy-heading">买到的商品</h2></div>
        <c:set var="orderList" value="${buyOrders}"/>
        <c:set var="isSeller" value="${false}"/>
        <c:set var="emptyOrdersTitle" value="暂无购买订单"/>
        <c:set var="emptyOrdersMessage" value="在商品详情页创建订单后，可在这里查看进度。"/>
        <%@ include file="fragments/orders-list.jspf" %>
    </section>
    <section class="surface" id="sell-orders" aria-labelledby="sell-heading">
        <div class="section-heading"><h2 id="sell-heading">卖出的商品</h2></div>
        <c:set var="orderList" value="${sellOrders}"/>
        <c:set var="isSeller" value="${true}"/>
        <c:set var="emptyOrdersTitle" value="暂无出售订单"/>
        <c:set var="emptyOrdersMessage" value="同学下单后，可在这里接受订单。"/>
        <%@ include file="fragments/orders-list.jspf" %>
    </section>
</div>
<%@ include file="fragments/foot.jspf" %>
