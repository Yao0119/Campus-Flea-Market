<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="${item.title}"/>
<c:set var="navPage" value="market"/>
<%@ include file="fragments/head.jspf" %>
<nav class="breadcrumbs" aria-label="当前位置"><a href="${context}/market#listings">逛集市</a><span aria-hidden="true">/</span><span>商品详情</span></nav>
<article class="item-layout">
    <div class="item-image photo-fallback">
        <c:choose>
            <c:when test="${item.hasImage}"><img src="${context}/image?id=${item.id}" alt="<c:out value='${item.title}'/>的实物照片"></c:when>
            <c:otherwise><span>暂无图片</span></c:otherwise>
        </c:choose>
    </div>
    <div class="item-panel">
        <div class="pills">
            <span class="pill"><c:out value="${item.categoryName}"/></span>
            <span class="pill pill-${fn:toLowerCase(item.status)}">${itemStatuses[item.status]}</span>
        </div>
        <h1><c:out value="${item.title}"/></h1>
        <p class="detail-prices"><strong>¥ <fmt:formatNumber value="${item.price}" minFractionDigits="0" maxFractionDigits="2"/></strong><span>原价 ¥ <fmt:formatNumber value="${item.originalPrice}" minFractionDigits="0" maxFractionDigits="2"/></span></p>
        <dl class="item-facts">
            <div><dt>卖家</dt><dd><c:out value="${item.sellerName}"/></dd></div>
            <div><dt>新旧程度</dt><dd>${conditions[item.condition]}</dd></div>
            <div><dt>生产日期</dt><dd><c:out value="${item.productionDate}"/></dd></div>
        </dl>
        <div class="item-description">
            <h2>物品简介</h2>
            <p><c:out value="${item.description}"/></p>
        </div>
        <c:if test="${not empty item.reviewNote and (currentUser.id == item.sellerId or currentUser.role == 'ADMIN')}">
            <p class="feedback feedback-error">审核备注　<c:out value="${item.reviewNote}"/></p>
        </c:if>
        <div class="item-actions">
            <c:if test="${item.status == 'ON_SALE'}">
                <c:choose>
                    <c:when test="${empty currentUser}">
                        <a class="button button-primary" href="${context}/login">登录后购买</a>
                    </c:when>
                    <c:when test="${currentUser.role == 'USER' and currentUser.id != item.sellerId}">
                        <form method="post" action="${context}/orders">
                            <%@ include file="fragments/csrf.jspf" %>
                            <input type="hidden" name="action" value="create">
                            <input type="hidden" name="itemId" value="${item.id}">
                            <button class="button button-primary" type="submit">创建购买订单</button>
                        </form>
                    </c:when>
                </c:choose>
                <a class="button button-secondary" href="#messages">留言咨询</a>
            </c:if>
            <c:if test="${currentUser.role == 'USER' and currentUser.id == item.sellerId}">
                <a class="quiet-link" href="${context}/me#my-items">管理我的发布</a>
            </c:if>
        </div>
        <c:if test="${currentUser.role == 'USER' and currentUser.id != item.sellerId and item.status == 'ON_SALE'}"><p class="muted fine-print">下单后商品将被预订。双方可通过留言沟通，线下面交。</p></c:if>
    </div>
</article>
<section class="surface consultation" id="messages" aria-labelledby="consultation-heading">
    <div class="section-heading">
        <h2 id="consultation-heading">留言咨询</h2>
        <span class="muted">${fn:length(messages)} 条留言</span>
    </div>
    <c:choose>
        <c:when test="${empty messages}"><p class="muted">暂无留言。</p></c:when>
        <c:otherwise>
            <ol class="message-list">
                <c:forEach items="${messages}" var="message">
                    <li>
                        <div class="message-meta"><strong><c:out value="${message.authorName}"/></strong><c:if test="${message.authorId == item.sellerId}"><span class="pill">卖家</span></c:if><span><fmt:formatDate value="${message.createdAt}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></span></div>
                        <p><c:out value="${message.body}"/></p>
                    </li>
                </c:forEach>
            </ol>
        </c:otherwise>
    </c:choose>
    <c:if test="${item.status == 'ON_SALE'}">
        <c:choose>
            <c:when test="${currentUser.role == 'USER'}">
                <form class="form-stack message-form" method="post" action="${context}/item">
                    <%@ include file="fragments/csrf.jspf" %>
                    <input type="hidden" name="id" value="${item.id}">
                    <label class="field" for="message-body">写留言</label>
                    <textarea id="message-body" name="body" rows="3" maxlength="400" required placeholder="问问物品细节，或沟通面交安排"><c:out value="${param.body}"/></textarea>
                    <button type="submit" class="button button-primary">发表留言</button>
                </form>
            </c:when>
            <c:when test="${empty currentUser}"><p class="muted"><a href="${context}/login">登录</a>后可发表留言。</p></c:when>
        </c:choose>
    </c:if>
</section>
<%@ include file="fragments/foot.jspf" %>
