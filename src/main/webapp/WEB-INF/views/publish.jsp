<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="${empty item ? '发布闲置' : '编辑商品'}"/>
<c:set var="data" value="${empty form ? item : form}"/>
<%@ include file="fragments/head.jspf" %>
<nav class="breadcrumbs" aria-label="当前位置"><a href="${context}/me#my-items">我的发布</a><span aria-hidden="true">/</span><span>${pageTitle}</span></nav>
<div class="page-heading">
    <h1>${pageTitle}</h1>
    <p>${empty item ? '填写商品信息。审核通过后，商品将在集市展示。' : '修改后商品将重新提交审核。'}</p>
</div>
<form id="publish-form" method="post" action="${context}/publish" enctype="multipart/form-data" class="publish-form">
    <%@ include file="fragments/csrf.jspf" %>
    <input type="hidden" name="action" value="save">
    <c:if test="${not empty item}"><input type="hidden" name="id" value="${item.id}"></c:if>
    <div class="publish-layout">
        <section class="surface form-stack">
            <h2>商品信息</h2>
            <label class="field">商品名称<input name="title" type="text" required minlength="2" maxlength="80" value="<c:out value='${data.title}'/>" placeholder="例如 高等数学教材（上册）"></label>
            <div class="form-pair">
                <label class="field">分类
                    <select name="categoryId" required>
                        <option value="">选择分类</option>
                        <c:forEach items="${categories}" var="category">
                            <option value="${category.id}"<c:if test="${fn:trim(data.categoryId) == fn:trim(category.id)}"> selected</c:if>><c:out value="${category.name}"/></option>
                        </c:forEach>
                    </select>
                </label>
                <label class="field">新旧程度
                    <select name="condition" required>
                        <option value="">选择新旧程度</option>
                        <option value="NEW"<c:if test="${data.condition == 'NEW'}"> selected</c:if>>全新</option>
                        <option value="LIKE_NEW"<c:if test="${data.condition == 'LIKE_NEW'}"> selected</c:if>>几乎全新</option>
                        <option value="GOOD"<c:if test="${data.condition == 'GOOD'}"> selected</c:if>>良好</option>
                        <option value="FAIR"<c:if test="${data.condition == 'FAIR'}"> selected</c:if>>有使用痕迹</option>
                    </select>
                </label>
            </div>
            <div class="form-pair">
                <label class="field">原价（元）<input name="originalPrice" required type="number" min="0.01" max="99999999.99" step="0.01" inputmode="decimal" value="<c:out value='${data.originalPrice}'/>"></label>
                <label class="field">售价（元）<input name="price" required type="number" min="0.01" max="99999999.99" step="0.01" inputmode="decimal" value="<c:out value='${data.price}'/>"></label>
            </div>
            <label class="field">生产日期<input name="productionDate" type="date" required min="1000-01-01" max="${today}" value="<c:out value='${data.productionDate}'/>"></label>
            <label class="field">物品简介<textarea name="description" required rows="5" minlength="4" maxlength="600" placeholder="描述使用情况、配件、瑕疵或可面交的地点"><c:out value="${data.description}"/></textarea></label>
        </section>
        <section class="surface form-stack upload-panel">
            <h2>商品图片</h2>
            <div class="upload-preview photo-fallback">
                <img id="upload-preview" alt="商品图片预览"<c:choose><c:when test="${not empty item and item.hasImage}"> src="${context}/image?id=${item.id}"</c:when><c:otherwise> hidden</c:otherwise></c:choose>>
                <span id="upload-placeholder"<c:if test="${not empty item and item.hasImage}"> hidden</c:if>>选择一张商品实物照片</span>
            </div>
            <label class="field">上传文件
                <input id="upload-image" name="image" type="file" accept="image/jpeg,image/png,image/webp" aria-describedby="upload-rule"<c:if test="${empty item}"> required</c:if>>
                <small id="upload-rule">支持 JPG、PNG 或 WebP，最大 5 MB。${empty item ? '' : ' 如无需更换可留空。'}</small>
            </label>
        </section>
    </div>
    <div class="form-actions">
        <button type="submit" class="button button-primary">提交审核</button>
        <a class="button button-secondary" href="${context}/me#my-items">返回我的发布</a>
    </div>
</form>
<%@ include file="fragments/foot.jspf" %>
