package com.coelhotechne.inventory_management_ctp.modules.globalClass.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

//Antes da seguranca: limita tentativas por IP nas rotas publicas e o tamanho do corpo de qualquer requisicao.
//Contagem em memoria, por instancia: com varias instancias, cada uma aplica o limite (use tambem o proxy/WAF).
//O IP e o do cliente quando FORWARD_HEADERS_STRATEGY esta configurado atras de um proxy reverso
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@EnableConfigurationProperties(RequestLimitProperties.class)
public class RequestLimitFilter extends OncePerRequestFilter {
    private static final int CLEANUP_EVERY = 1000;

    private record Rule(String name, int limit, Duration window) {
    }

    private static final class Window {
        final long start;
        final AtomicInteger count = new AtomicInteger();

        Window(long start) {
            this.start = start;
        }
    }

    private final RequestLimitProperties properties;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong requests = new AtomicLong();

    public RequestLimitFilter(RequestLimitProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long max = properties.maxRequestSize().toBytes();
        if (request.getContentLengthLong() > max) {
            problem(response, 413, "Payload too large", "Request body must have at most " + properties.maxRequestSize().toKilobytes() + " KB");
            return;
        }
        Rule rule = properties.rateLimitEnabled() ? rule(request) : null;
        if (rule != null) {
            long now = System.currentTimeMillis();
            long windowMillis = rule.window().toMillis();
            String key = rule.name() + "|" + request.getRemoteAddr();
            Window w = windows.compute(key, (k, current) -> current == null || now - current.start >= windowMillis ? new Window(now) : current);
            if (w.count.incrementAndGet() > rule.limit()) {
                long retry = Math.max(1, (w.start + windowMillis - now + 999) / 1000);
                response.setHeader("Retry-After", String.valueOf(retry));
                problem(response, 429, "Too many requests", "Too many attempts; try again in " + retry + " seconds");
                return;
            }
            if (requests.incrementAndGet() % CLEANUP_EVERY == 0) {
                windows.entrySet().removeIf(e -> now - e.getValue().start >= Duration.ofHours(1).toMillis());
            }
        }
        //Corpo sem Content-Length (chunked): conta enquanto le
        chain.doFilter(request.getContentLengthLong() < 0 ? new LimitedRequest(request, max) : request, response);
    }

    private Rule rule(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        //Link de confirmacao dos alertas (publico): impede testar tokens em massa
        if (path.equals("/api/v1/alert-recipients/confirm") || path.equals("/api/v1/auth/verify-email")
                || path.equals("/api/v1/auth/cnpj-claims/challenge")) {
            return new Rule("confirm", properties.confirmPerMinute(), Duration.ofMinutes(1));
        }
        if (!"POST".equals(request.getMethod())) {
            return null;
        }
        if (path.equals("/api/v1/auth/login")) {
            return new Rule("login", properties.loginPerMinute(), Duration.ofMinutes(1));
        }
        //Codigo do e-mail: alem das 5 tentativas por codigo, limita testes em massa por IP
        if (path.equals("/api/v1/auth/login/verify")) {
            return new Rule("login-verify", properties.loginPerMinute(), Duration.ofMinutes(1));
        }
        if (path.equals("/api/v1/auth/refresh") || path.equals("/api/v1/auth/logout")) {
            return new Rule("refresh", properties.refreshPerMinute(), Duration.ofMinutes(1));
        }
        //Reenvio do link de confirmacao: mesmo limite do cadastro
        //Reivindicacao de CNPJ cria cadastro como o signup
        if (path.equals("/api/v1/auth/verify-email/resend") || path.equals("/api/v1/auth/cnpj-claims")) {
            return new Rule("resend", properties.signupPerHour(), Duration.ofHours(1));
        }
        //Pedido de link de senha: envia e-mail, mesmo limite do cadastro (o endereco tambem tem intervalo minimo)
        if (path.equals("/api/v1/auth/password/forgot")) {
            return new Rule("forgot", properties.signupPerHour(), Duration.ofHours(1));
        }
        //Redefinicao com o token do e-mail: impede testar tokens em massa
        if (path.equals("/api/v1/auth/password/reset")) {
            return new Rule("reset", properties.confirmPerMinute(), Duration.ofMinutes(1));
        }
        if (path.equals("/api/v1/auth/signup")) {
            return new Rule("signup", properties.signupPerHour(), Duration.ofHours(1));
        }
        //Troca da propria senha exige a senha atual: mesmo limite do login
        if (path.equals("/api/v1/users/me/password")) {
            return new Rule("password", properties.passwordChangePerMinute(), Duration.ofMinutes(1));
        }
        if (path.startsWith("/api/v1/webhooks/")) {
            return new Rule("webhook", properties.webhookPerMinute(), Duration.ofMinutes(1));
        }
        return null;
    }

    private static void problem(HttpServletResponse response, int status, String title, String detail) throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + title + "\",\"status\":" + status
                + ",\"detail\":\"" + detail + "\"}");
    }

    private static final class LimitedRequest extends HttpServletRequestWrapper {
        private final long max;

        LimitedRequest(HttpServletRequest request, long max) {
            super(request);
            this.max = max;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            ServletInputStream in = super.getInputStream();
            return new ServletInputStream() {
                private long read;

                @Override
                public int read() throws IOException {
                    int b = in.read();
                    if (b >= 0 && ++read > max) {
                        throw new IOException("Request body too large");
                    }
                    return b;
                }

                @Override
                public int read(byte[] buffer, int offset, int length) throws IOException {
                    int n = in.read(buffer, offset, length);
                    if (n > 0 && (read += n) > max) {
                        throw new IOException("Request body too large");
                    }
                    return n;
                }

                @Override
                public boolean isFinished() {
                    return in.isFinished();
                }

                @Override
                public boolean isReady() {
                    return in.isReady();
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    in.setReadListener(listener);
                }
            };
        }
    }
}
