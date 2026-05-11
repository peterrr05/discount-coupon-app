package adapters.web.filter;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

@Component
public class ClientIpResolver {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String X_REAL_IP = "X-Real-IP";

    public String resolve(HttpServletRequest request) {
        String forwarded = firstNonBlankHeader(request, X_FORWARDED_FOR);
        if (forwarded != null) {
            return firstHop(forwarded);
        }
        String realIp = firstNonBlankHeader(request, X_REAL_IP);
        if (realIp != null) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    private String firstNonBlankHeader(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }

    private String firstHop(String forwardedHeader) {
        int comma = forwardedHeader.indexOf(',');
        if (comma < 0) {
            return forwardedHeader.trim();
        }
        return forwardedHeader.substring(0, comma).trim();
    }
}
