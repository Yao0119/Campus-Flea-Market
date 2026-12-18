<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="操作提示"/>
<%@ include file="fragments/head.jspf" %>
<section class="empty-state error-page">
    <c:if test="${not empty errorStatus}"><p class="error-number"><c:out value="${errorStatus}"/></p></c:if>
    <h1>页面暂不可用</h1>
    <p><c:out value="${empty error ? '你访问的页面暂时无法显示。' : error}"/></p>
    <a class="button button-primary" href="${context}/market">返回集市</a>
</section>
<%@ include file="fragments/foot.jspf" %>
