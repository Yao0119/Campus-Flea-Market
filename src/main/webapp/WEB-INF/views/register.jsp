<%@ include file="fragments/tags.jspf" %>
<c:set var="pageTitle" value="注册账号"/>
<%@ include file="fragments/head.jspf" %>
<section class="auth-layout" aria-labelledby="register-title">
    <div class="auth-art">
        <img src="${context}/assets/market-hero.webp" alt="图书馆桌上的二手书和随身物品">
        <div><span>环校集</span><p>好物在校园流转</p></div>
    </div>
    <div class="auth-panel">
        <h1 id="register-title">注册账号</h1>
        <form method="post" action="${context}/register" class="form-stack">
            <%@ include file="fragments/csrf.jspf" %>
            <label class="field">用户名<input name="username" required minlength="3" maxlength="24" pattern="[A-Za-z0-9_]{3,24}" autocomplete="username" aria-describedby="username-rule" value="<c:out value='${param.username}'/>"><small id="username-rule">3–24 位英文字母、数字或下划线</small></label>
            <label class="field">昵称<input name="nickname" required minlength="2" maxlength="30" autocomplete="nickname" value="<c:out value='${param.nickname}'/>"></label>
            <label class="field">密码<input name="password" type="password" required minlength="8" maxlength="64" autocomplete="new-password" aria-describedby="password-rule"><small id="password-rule">8–64 个字符</small></label>
            <label class="field">确认密码<input name="confirmPassword" type="password" required minlength="8" maxlength="64" autocomplete="new-password"></label>
            <label class="field">邮箱 <span class="optional">选填</span><input type="email" name="email" maxlength="100" autocomplete="email" value="<c:out value='${param.email}'/>"></label>
            <label class="field">手机号 <span class="optional">选填</span><input type="tel" name="phone" maxlength="20" autocomplete="tel" value="<c:out value='${param.phone}'/>"></label>
            <button type="submit" class="button button-primary button-wide">注册账号</button>
        </form>
        <p class="form-foot">已有账号？ <a href="${context}/login">登录</a></p>
    </div>
</section>
<%@ include file="fragments/foot.jspf" %>
