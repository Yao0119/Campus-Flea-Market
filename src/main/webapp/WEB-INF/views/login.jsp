<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="登录"/>
<%@ include file="fragments/head.jspf" %>
<section class="auth-layout" aria-labelledby="login-title">
    <div class="auth-art">
        <img src="${context}/assets/market-hero.webp" alt="图书馆桌上的二手书和随身物品">
        <div><span>环校集</span><p>好物在校园流转</p></div>
    </div>
    <div class="auth-panel">
        <h1 id="login-title">登录</h1>
        <p class="muted auth-note">登录后发布闲置、留言和下单。</p>
        <form method="post" action="${context}/login" class="form-stack">
            <%@ include file="fragments/csrf.jspf" %>
            <label class="field">用户名<input name="username" required maxlength="24" autocomplete="username" value="<c:out value='${param.username}'/>"></label>
            <label class="field">密码<input name="password" type="password" required maxlength="64" autocomplete="current-password"></label>
            <button type="submit" class="button button-primary button-wide">登录</button>
        </form>
        <p class="form-foot">还没有账号？ <a href="${context}/register">注册</a></p>
    </div>
</section>
<%@ include file="fragments/foot.jspf" %>
