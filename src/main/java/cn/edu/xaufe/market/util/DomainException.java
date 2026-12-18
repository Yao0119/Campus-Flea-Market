package cn.edu.xaufe.market.util;

/**
 * 业务领域异常。
 * 携带对应的 HTTP 状态码（默认 400），由控制层统一捕获并呈现给用户。
 */
public final class DomainException extends RuntimeException {
    private final int status;

    /** 构造默认状态码为 400（请求参数错误）的业务异常。 */
    public DomainException(String message) {
        this(400, message);
    }

    /** 构造指定 HTTP 状态码（如 403、404、409）的业务异常。 */
    public DomainException(int status, String message) {
        super(message);
        this.status = status;
    }

    /** 返回建议的 HTTP 响应状态码。 */
    public int getStatus() {
        return status;
    }
}
