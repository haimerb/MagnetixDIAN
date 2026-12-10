package com.magnetixdian.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TenantAccessFilter extends OncePerRequestFilter {

    private static final Pattern RUTA_EMPRESA = Pattern.compile("^/api/empresas/(\\d+)(?:/|$)");

    private final AutorizacionEmpresa autorizacion;

    @Value("${magnetixdian.seguridad.tenant-filter-enabled:false}")
    private boolean enabled;

    public TenantAccessFilter(AutorizacionEmpresa autorizacion) {
        this.autorizacion = autorizacion;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (enabled) {
            Long empresaId = null;

            // 1. Primero intentar obtener del atributo de petición (JWT claim)
            Object attrEmpresaId = request.getAttribute(JwtAuthFilter.EMPRESA_ACTUAL_ATTR);
            if (attrEmpresaId instanceof Long) {
                empresaId = (Long) attrEmpresaId;
            } else if (attrEmpresaId instanceof String) {
                try {
                    empresaId = Long.valueOf((String) attrEmpresaId);
                } catch (NumberFormatException ignored) {}
            }

            // 2. Si no hay en JWT, intentar extraer de la URL
            if (empresaId == null) {
                Matcher ruta = RUTA_EMPRESA.matcher(request.getRequestURI());
                if (ruta.find()) {
                    try {
                        empresaId = Long.valueOf(ruta.group(1));
                    } catch (NumberFormatException ignored) {}
                }
            }

            // 3. Si tenemos empresaId, verificar autorización
            if (empresaId != null) {
                try {
                    autorizacion.verificar(empresaId, SecurityContextHolder.getContext().getAuthentication());
                } catch (AccessDeniedException ex) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN, "Acceso denegado");
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
