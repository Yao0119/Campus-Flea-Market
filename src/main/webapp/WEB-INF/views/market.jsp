<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="逛集市"/>
<c:set var="navPage" value="market"/>
<%@ include file="fragments/head.jspf" %>
<section class="market-hero">
    <div class="hero-copy">
        <h1>校园闲置，<br>就近交易。</h1>
        <p>从课本到宿舍好物，找找同学正在转让的闲置。</p>
        <a class="hero-link" href="#listings">浏览商品 <span aria-hidden="true">↓</span></a>
    </div>
    <img class="hero-image" src="${context}/assets/market-hero.webp" alt="图书馆桌上的旧书、布袋和耳机">
</section>
<section class="market-section" id="listings" aria-labelledby="listings-title">
    <div class="section-heading">
        <h2 id="listings-title">在售商品</h2>
        <span class="muted results-count">共 ${fn:length(items)} 件</span>
    </div>
    <form class="catalog-form" method="get" action="${context}/market#listings">
        <div class="search-row">
            <label class="sr-only" for="search-query">搜索商品</label>
            <div class="search-input">
                <span class="search-icon" aria-hidden="true"></span>
                <input id="search-query" name="q" type="search" maxlength="80" value="<c:out value='${param.q}'/>" placeholder="输入商品名称或关键词">
            </div>
            <button class="button button-primary" type="submit">搜索商品</button>
        </div>
        <div class="filter-row">
            <label class="filter-field"><span>分类</span>
                <select name="category">
                    <option value="">不限</option>
                    <c:forEach items="${categories}" var="category">
                        <option value="${category.id}"<c:if test="${param.category == fn:trim(category.id)}"> selected</c:if>><c:out value="${category.name}"/></option>
                    </c:forEach>
                </select>
            </label>
            <label class="filter-field"><span>成色</span>
                <select name="condition">
                    <option value="">不限</option>
                    <option value="NEW"<c:if test="${param.condition == 'NEW'}"> selected</c:if>>全新</option>
                    <option value="LIKE_NEW"<c:if test="${param.condition == 'LIKE_NEW'}"> selected</c:if>>几乎全新</option>
                    <option value="GOOD"<c:if test="${param.condition == 'GOOD'}"> selected</c:if>>良好</option>
                    <option value="FAIR"<c:if test="${param.condition == 'FAIR'}"> selected</c:if>>有使用痕迹</option>
                </select>
            </label>
            <div class="filter-price">
                <span class="filter-label">售价</span>
                <label class="sr-only" for="filter-minimum">最低售价（元）</label>
                <input type="number" step="0.01" min="0" id="filter-minimum" name="minPrice" inputmode="decimal" placeholder="最低" value="<c:out value='${param.minPrice}'/>">
                <span aria-hidden="true">至</span>
                <label class="sr-only" for="filter-maximum">最高售价（元）</label>
                <input type="number" step="0.01" min="0" id="filter-maximum" name="maxPrice" inputmode="decimal" placeholder="最高" value="<c:out value='${param.maxPrice}'/>">
            </div>
            <label class="filter-field"><span>排序</span>
                <select name="sort">
                    <option value="latest">最新发布</option>
                    <option value="price_asc"<c:if test="${param.sort == 'price_asc'}"> selected</c:if>>价格从低到高</option>
                    <option value="price_desc"<c:if test="${param.sort == 'price_desc'}"> selected</c:if>>价格从高到低</option>
                </select>
            </label>
            <c:if test="${not empty param.q or not empty param.category or not empty param.condition or not empty param.minPrice or not empty param.maxPrice or (not empty param.sort and param.sort != 'latest')}">
                <a class="quiet-link reset-link" href="${context}/market#listings">清除筛选</a>
            </c:if>
        </div>
    </form>
    <c:choose>
        <c:when test="${empty items}">
            <div class="empty-state">
                <h3>没有找到符合条件的商品</h3>
                <p>试试其他关键词，或放宽价格、成色条件。</p>
                <a class="button button-secondary" href="${context}/market#listings">查看全部商品</a>
            </div>
        </c:when>
        <c:otherwise>
            <div class="product-grid">
                <c:forEach items="${items}" var="item">
                    <article class="product-card">
                        <a class="product-link" href="${context}/item?id=${item.id}">
                            <div class="product-photo photo-fallback">
                                <c:choose>
                                    <c:when test="${item.hasImage}">
                                        <img src="${context}/image?id=${item.id}" alt="" loading="lazy">
                                    </c:when>
                                    <c:otherwise><span aria-hidden="true">暂无图片</span></c:otherwise>
                                </c:choose>
                            </div>
                            <div class="product-info">
                                <p class="product-meta"><span><c:out value="${item.categoryName}"/></span><span>${conditions[item.condition]}</span></p>
                                <h3><c:out value="${item.title}"/></h3>
                                <p class="product-prices">
                                    <strong>¥ <fmt:formatNumber value="${item.price}" minFractionDigits="0" maxFractionDigits="2"/></strong>
                                    <c:if test="${item.originalPrice gt item.price}"><del>¥ <fmt:formatNumber value="${item.originalPrice}" minFractionDigits="0" maxFractionDigits="2"/></del></c:if>
                                </p>
                            </div>
                        </a>
                    </article>
                </c:forEach>
            </div>
        </c:otherwise>
    </c:choose>
</section>
<%@ include file="fragments/foot.jspf" %>
