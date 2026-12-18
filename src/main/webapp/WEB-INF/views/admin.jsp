<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="管理后台"/>
<c:set var="navPage" value="admin"/>
<c:set var="tab" value="${(param.tab == 'users' or param.tab == 'orders' or param.tab == 'transactions') ? param.tab : 'items'}"/>
<%@ include file="fragments/head.jspf" %>
<div class="page-heading">
    <h1>管理后台</h1>
    <p>审核商品、处理违规发布，并查询订单与成交记录。</p>
</div>
<nav class="admin-tabs" aria-label="后台分区">
    <a href="${context}/admin?tab=items"<c:if test="${tab == 'items'}"> aria-current="page"</c:if>>商品审核</a>
    <a href="${context}/admin?tab=users"<c:if test="${tab == 'users'}"> aria-current="page"</c:if>>用户管理</a>
    <a href="${context}/admin?tab=orders"<c:if test="${tab == 'orders'}"> aria-current="page"</c:if>>订单查询</a>
    <a href="${context}/admin?tab=transactions"<c:if test="${tab == 'transactions'}"> aria-current="page"</c:if>>交易记录</a>
</nav>
<c:choose>
    <c:when test="${tab == 'items'}">
        <section class="surface admin-surface" aria-labelledby="admin-heading">
            <div class="section-heading"><h2 id="admin-heading">商品审核</h2><span class="muted">共 ${fn:length(items)} 件</span></div>
            <c:choose>
                <c:when test="${empty items}"><div class="empty-inline"><h3>暂无商品记录</h3><p>用户提交商品后，可在此处审核。</p></div></c:when>
                <c:otherwise>
                    <div class="table-scroll" tabindex="0" role="region" aria-label="商品审核列表">
                        <table class="data-table admin-items">
                            <thead><tr><th scope="col">商品</th><th scope="col">卖家</th><th scope="col">售价</th><th scope="col">状态</th><th scope="col">审核操作</th></tr></thead>
                            <tbody>
                                <c:forEach items="${items}" var="item">
                                    <tr>
                                        <td>
                                            <div class="admin-product">
                                                <c:if test="${item.hasImage}"><img src="${context}/image?id=${item.id}" alt="" loading="lazy"></c:if>
                                                <div><strong><a href="${context}/item?id=${item.id}"><c:out value="${item.title}"/></a></strong><small><c:out value="${item.categoryName}"/></small></div>
                                            </div>
                                        </td>
                                        <td><c:out value="${item.sellerName}"/></td>
                                        <td class="no-wrap">¥ <fmt:formatNumber value="${item.price}" minFractionDigits="0" maxFractionDigits="2"/></td>
                                        <td><span class="pill pill-${fn:toLowerCase(item.status)}">${itemStatuses[item.status]}</span><c:if test="${not empty item.reviewNote}"><small><c:out value="${item.reviewNote}"/></small></c:if></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${item.status == 'PENDING' or item.status == 'ON_SALE' or item.status == 'RESERVED'}">
                                                    <div class="admin-item-actions">
                                                        <c:if test="${item.status == 'PENDING'}">
                                                            <form method="post" action="${context}/admin">
                                                                <%@ include file="fragments/csrf.jspf" %>
                                                                <input type="hidden" name="tab" value="items">
                                                                <input type="hidden" name="id" value="${item.id}">
                                                                <button class="button button-primary button-small" name="action" value="approve" type="submit">审核通过</button>
                                                            </form>
                                                        </c:if>
                                                        <details class="review-toggle"<c:if test="${param.id == fn:trim(item.id) and (param.action == 'reject' or param.action == 'remove')}"> open</c:if>>
                                                            <summary class="text-button">${item.status == 'PENDING' ? '退回' : '违规下架'}</summary>
                                                            <form method="post" action="${context}/admin" class="review-form">
                                                                <%@ include file="fragments/csrf.jspf" %>
                                                                <input type="hidden" name="tab" value="items">
                                                                <input type="hidden" name="id" value="${item.id}">
                                                                <c:if test="${item.status == 'RESERVED'}"><p class="muted fine-print">下架将取消未完成订单。</p></c:if>
                                                                <label class="field">处理原因<textarea name="reason" required minlength="2" maxlength="200" rows="2"><c:if test="${param.id == fn:trim(item.id)}"><c:out value="${param.reason}"/></c:if></textarea></label>
                                                                <button type="submit" class="button button-secondary button-small" name="action" value="${item.status == 'PENDING' ? 'reject' : 'remove'}">${item.status == 'PENDING' ? '确认退回' : '确认下架'}</button>
                                                            </form>
                                                        </details>
                                                    </div>
                                                </c:when>
                                                <c:otherwise><span class="muted">—</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:when>
    <c:when test="${tab == 'users'}">
        <section class="surface admin-surface" aria-labelledby="admin-heading">
            <div class="section-heading"><h2 id="admin-heading">用户管理</h2><span class="muted">共 ${fn:length(users)} 人</span></div>
            <div class="table-scroll" tabindex="0" role="region" aria-label="用户列表">
                <table class="data-table admin-users">
                    <thead><tr><th scope="col">用户</th><th scope="col">联系方式</th><th scope="col">角色</th><th scope="col">状态</th><th scope="col">操作</th></tr></thead>
                    <tbody>
                        <c:forEach items="${users}" var="user">
                            <tr>
                                <td><strong><c:out value="${user.nickname}"/></strong><small><c:out value="${user.username}"/></small></td>
                                <td><c:if test="${empty user.email and empty user.phone}"><span class="muted">—</span></c:if><c:if test="${not empty user.email}"><span class="break-text"><c:out value="${user.email}"/></span></c:if><c:if test="${not empty user.phone}"><small><c:out value="${user.phone}"/></small></c:if></td>
                                <td>${roles[user.role]}</td>
                                <td><span class="pill pill-${fn:toLowerCase(user.status)}">${user.status == 'ACTIVE' ? '正常' : '已停用'}</span></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${user.role == 'USER'}">
                                            <form method="post" action="${context}/admin">
                                                <%@ include file="fragments/csrf.jspf" %>
                                                <input type="hidden" name="tab" value="users">
                                                <input type="hidden" name="id" value="${user.id}">
                                                <c:choose>
                                                    <c:when test="${user.status == 'ACTIVE'}"><button class="button button-secondary button-small" name="action" value="disable" type="submit" data-confirm="停用这个用户账号？">停用账号</button></c:when>
                                                    <c:otherwise><button class="button button-primary button-small" name="action" value="enable" type="submit">启用账号</button></c:otherwise>
                                                </c:choose>
                                            </form>
                                        </c:when>
                                        <c:otherwise><span class="muted">—</span></c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </c:when>
    <c:otherwise>
        <c:set var="tableTitle" value="${tab == 'orders' ? '订单查询' : '交易记录'}"/>
        <c:set var="records" value="${tab == 'orders' ? orders : transactions}"/>
        <section class="surface admin-surface" aria-labelledby="admin-heading">
            <div class="section-heading"><h2 id="admin-heading">${tableTitle}</h2><span class="muted">共 ${fn:length(records)} 条</span></div>
            <c:choose>
                <c:when test="${empty records}"><div class="empty-inline"><h3>暂无${tab == 'orders' ? '订单' : '成交'}记录</h3><p>${tab == 'orders' ? '新订单会显示在此处。' : '买家确认成交后，订单会出现在此处。'}</p></div></c:when>
                <c:otherwise>
                    <div class="table-scroll" tabindex="0" role="region" aria-label="${tableTitle}列表">
                        <table class="data-table admin-orders">
                            <thead><tr><th scope="col">订单编号</th><th scope="col">商品</th><th scope="col">买家</th><th scope="col">卖家</th><th scope="col">金额</th><th scope="col">状态</th><th scope="col">${tab == 'orders' ? '下单时间' : '成交时间'}</th></tr></thead>
                            <tbody>
                                <c:forEach items="${records}" var="order">
                                    <tr><td><c:out value="${order.id}"/></td><td><strong><c:out value="${order.itemTitle}"/></strong></td><td><c:out value="${order.buyerName}"/></td><td><c:out value="${order.sellerName}"/></td><td class="no-wrap">¥ <fmt:formatNumber value="${order.price}" minFractionDigits="0" maxFractionDigits="2"/></td><td><span class="pill pill-${fn:toLowerCase(order.status)}">${orderStatuses[order.status]}</span></td><td class="no-wrap"><fmt:formatDate value="${tab == 'orders' ? order.createdAt : order.completedAt}" pattern="yyyy-MM-dd HH:mm" timeZone="Asia/Shanghai"/></td></tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </section>
    </c:otherwise>
</c:choose>
<%@ include file="fragments/foot.jspf" %>
