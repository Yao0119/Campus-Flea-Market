package cn.edu.xaufe.market.util;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * HTTP 表单参数提取与服务端合法性校验工具类。
 * 校验不通过时统一抛出 {@link DomainException}，携带中文错误提示。
 */
public final class Forms {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,24}");
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern PHONE = Pattern.compile("[+0-9 ()-]{5,20}");
    private static final Pattern MONEY = Pattern.compile("[0-9]{1,8}(?:\\.[0-9]{1,2})?");
    private static final Set<String> CONDITIONS = Set.of("NEW", "LIKE_NEW", "GOOD", "FAIR");

    private Forms() {}

    /** 读取并去除首尾空白的请求参数，缺省返回空字符串。 */
    public static String value(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.strip();
    }

    /** 按 Unicode 码点数校验文本参数长度范围（避免将 Emoji 等代理对误算为两个字符）。 */
    public static String text(HttpServletRequest request, String name, String label, int min, int max) {
        String value = value(request, name);
        int length = value.codePointCount(0, value.length());
        if (length < min || length > max) {
            throw new DomainException(label + "长度应为 " + min + "–" + max + " 个字符。");
        }
        return value;
    }

    /** 解析并校验正整数记录编号。 */
    public static int id(HttpServletRequest request, String name) {
        try {
            int id = Integer.parseInt(value(request, name));
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // 缺失或格式错误的编号统一返回相同提示，避免暴露解析细节
        }
        throw new DomainException("无效的记录编号。");
    }

    /** 校验用户名格式（3–24 位字母、数字或下划线）。 */
    public static String username(HttpServletRequest request) {
        String username = value(request, "username");
        if (!USERNAME.matcher(username).matches()) {
            throw new DomainException("用户名须为 3–24 位字母、数字或下划线。");
        }
        return username;
    }

    /** 校验密码长度（8–64 位，不做 strip 以保留用户输入的原始字符）。 */
    public static String password(HttpServletRequest request) {
        String password = request.getParameter("password");
        if (password == null || password.length() < 8 || password.length() > 64) {
            throw new DomainException("密码长度须为 8–64 个字符。");
        }
        return password;
    }

    /** 校验选填邮箱格式（允许为空）。 */
    public static String email(HttpServletRequest request) {
        String email = value(request, "email");
        if (email.length() > 100 || !email.isEmpty() && !EMAIL.matcher(email).matches()) {
            throw new DomainException("请输入有效的邮箱地址，也可以留空。");
        }
        return email;
    }

    /** 校验选填联系电话（允许为空，非空时须含数字且满足长度与字符集限制）。 */
    public static String phone(HttpServletRequest request) {
        String phone = value(request, "phone");
        if (!phone.isEmpty() && (!PHONE.matcher(phone).matches() || phone.chars().noneMatch(Character::isDigit))) {
            throw new DomainException("请输入有效的联系电话，也可以留空。");
        }
        return phone;
    }

    /**
     * 解析金额参数。
     *
     * @param optional 为 true 时允许留空（用于搜索筛选区间）；为 false 时必须严格大于 0
     */
    public static BigDecimal money(HttpServletRequest request, String name, String label, boolean optional) {
        String value = value(request, name);
        if (optional && value.isBlank()) {
            return null;
        }
        if (!MONEY.matcher(value).matches()) {
            throw new DomainException(label + "须为非负金额，至多保留两位小数。");
        }
        BigDecimal price = new BigDecimal(value);
        if (!optional && price.signum() == 0) {
            throw new DomainException(label + "必须大于 0 元。");
        }
        return price;
    }

    /** 校验商品生产日期（年份 >= 1000 且不晚于东八区当天）。 */
    public static LocalDate productionDate(HttpServletRequest request) {
        try {
            LocalDate date = LocalDate.parse(value(request, "productionDate"));
            if (date.getYear() >= 1000 && !date.isAfter(LocalDate.now(ZoneId.of("Asia/Shanghai")))) {
                return date;
            }
        } catch (DateTimeParseException ignored) {
            // 缺失或非法日期格式统一提示允许范围
        }
        throw new DomainException("请输入有效的生产日期，生产日期不得晚于今天。");
    }

    /** 校验商品新旧程度枚举值，筛选场景下允许留空。 */
    public static String condition(HttpServletRequest request, boolean optional) {
        String condition = value(request, "condition");
        if (optional && condition.isBlank()) {
            return "";
        }
        if (!CONDITIONS.contains(condition)) {
            throw new DomainException("请选择有效的新旧程度。");
        }
        return condition;
    }
}
