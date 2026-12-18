<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="个人中心"/>
<c:set var="navPage" value="me"/>
<%@ include file="fragments/head.jspf" %>
<div class="page-heading"><h1>个人中心</h1><p>编辑联系资料，管理在集市提交的商品。</p></div>
<div class="account-layout">
    <section class="surface profile-panel">
        <h2>编辑资料</h2>
        <p class="muted profile-username">用户名　<c:out value="${currentUser.username}"/></p>
        <form method="post" action="${context}/me" class="form-stack">
            <%@ include file="fragments/csrf.jspf" %>
            <label class="field">昵称<input name="nickname" required minlength="2" maxlength="30" autocomplete="nickname" value="<c:out value='${empty param.nickname ? currentUser.nickname : param.nickname}'/>"></label>
            <label class="field">邮箱 <span class="optional">选填</span><input type="email" name="email" maxlength="100" autocomplete="email" value="<c:out value='${param.email == null ? currentUser.email : param.email}'/>"></label>
            <label class="field">手机号 <span class="optional">选填</span><input type="tel" name="phone" maxlength="20" autocomplete="tel" value="<c:out value='${param.phone == null ? currentUser.phone : param.phone}'/>"></label>
            <button type="submit" class="button button-primary">保存资料</button>
        </form>
    </section>
    <section class="surface my-items" id="my-items" aria-labelledby="my-items-heading">
        <div class="section-heading"><h2 id="my-items-heading">我的发布</h2><a class="button button-primary" href="${context}/publish">发布闲置</a></div>
        <c:choose>
            <c:when test="${empty myItems}"><div class="empty-inline"><h3>还没有发布过商品</h3><p>有闲置物品时，可以从这里发起发布。</p></div></c:when>
            <c:otherwise>
                <div class="my-list">
                    <c:forEach items="${myItems}" var="item">
                        <article class="my-row">
                            <div class="my-photo photo-fallback">
                                <c:choose>
                                    <c:when test="${item.hasImage}"><img src="${context}/image?id=${item.id}" alt="" loading="lazy"></c:when>
                                    <c:otherwise><span>无图</span></c:otherwise>
                                </c:choose>
                            </div>
                            <div class="my-data">
                                <div class="my-title"><h3><a href="${context}/item?id=${item.id}"><c:out value="${item.title}"/></a></h3><span class="pill pill-${fn:toLowerCase(item.status)}">${itemStatuses[item.status]}</span></div>
                                <p><c:out value="${item.categoryName}"/> <span aria-hidden="true">/</span> ¥ <fmt:formatNumber value="${item.price}" minFractionDigits="0" maxFractionDigits="2"/></p>
                                <c:if test="${not empty item.reviewNote}"><p class="review-note">审核备注　<c:out value="${item.reviewNote}"/></p></c:if>
                            </div>
                            <div class="row-actions">
                                <c:if test="${item.canEdit}"><a class="text-button" href="${context}/publish?id=${item.id}">编辑</a></c:if>
                                <c:if test="${item.canWithdraw}">
                                    <form method="post" action="${context}/me">
                                        <%@ include file="fragments/csrf.jspf" %>
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button class="text-button" name="action" value="withdraw" type="submit">下架</button>
                                    </form>
                                </c:if>
                                <c:if test="${item.canDelete}">
                                    <form method="post" action="${context}/me" data-confirm="删除这件商品？">
                                        <%@ include file="fragments/csrf.jspf" %>
                                        <input type="hidden" name="id" value="${item.id}">
                                        <button class="text-button danger-link" name="action" value="delete" type="submit">删除</button>
                                    </form>
                                </c:if>
                            </div>
                        </article>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </section>
</div>
<%@ include file="fragments/foot.jspf" %>
