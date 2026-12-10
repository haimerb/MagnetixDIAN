package com.magnetixdian.application;

import com.magnetixdian.infrastructure.persistence.EmpresaConfigJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaConfigRepository;
import com.magnetixdian.infrastructure.persistence.EmpresaJpa;
import com.magnetixdian.infrastructure.persistence.EmpresaRepository;
import com.magnetixdian.infrastructure.persistence.UsuarioEmpresaJpa;
import com.magnetixdian.infrastructure.persistence.UsuarioEmpresaRepository;
import com.magnetixdian.infrastructure.persistence.UsuarioJpa;
import com.magnetixdian.infrastructure.persistence.UsuarioRepository;
import com.magnetixdian.interfaces.dto.CambiarEmpresaResponseDto;
import com.magnetixdian.interfaces.dto.EmpresaAccesoDto;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ServicioMultiEmpresa {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioEmpresaRepository usuarioEmpresaRepository;
    private final EmpresaRepository empresaRepository;
    private final EmpresaConfigRepository empresaConfigRepository;
    private final AuthService authService;
    private final JwtService jwtService;

    public ServicioMultiEmpresa(UsuarioRepository usuarioRepository,
                                UsuarioEmpresaRepository usuarioEmpresaRepository,
                                EmpresaRepository empresaRepository,
                                EmpresaConfigRepository empresaConfigRepository,
                                AuthService authService,
                                JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioEmpresaRepository = usuarioEmpresaRepository;
        this.empresaRepository = empresaRepository;
        this.empresaConfigRepository = empresaConfigRepository;
        this.authService = authService;
        this.jwtService = jwtService;
    }

    public List<EmpresaAccesoDto> listarEmpresasUsuario(String username) {
        UsuarioJpa usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        return usuarioEmpresaRepository.findByUsuarioId(usuario.getId()).stream()
                .map(ue -> new EmpresaAccesoDto(
                        ue.getEmpresa().getId(),
                        ue.getEmpresa().getNit(),
                        ue.getEmpresa().getRazonSocial(),
                        ue.getRolEmpresa(),
                        Boolean.TRUE.equals(ue.getEsPrincipal())
                ))
                .toList();
    }

    public CambiarEmpresaResponseDto cambiarEmpresaActual(String username, Long nuevaEmpresaId) {
        UsuarioJpa usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        // Verificar que el usuario tiene acceso a la empresa
        boolean tieneAcceso = usuarioEmpresaRepository.existsByUsuarioIdAndEmpresaId(usuario.getId(), nuevaEmpresaId);
        if (!tieneAcceso && (usuario.getEmpresa() == null || !nuevaEmpresaId.equals(usuario.getEmpresa().getId()))) {
            throw new AccessDeniedException("No tiene acceso a la empresa solicitada");
        }

        // Obtener la empresa
        EmpresaJpa empresa = empresaRepository.findById(nuevaEmpresaId)
                .orElseThrow(() -> new IllegalArgumentException("Empresa no encontrada"));

        // Generar nuevo access token con la nueva empresa
        List<String> roles = usuario.getRoles().stream().map(r -> r.getCode()).toList();
        String access = jwtService.generarAccessToken(username, roles, nuevaEmpresaId);

        // El refresh token se mantiene igual (no cambia al cambiar empresa)
        String refresh = authService.obtenerRefreshTokenActual(usuario.getId());

        return new CambiarEmpresaResponseDto(access, refresh, username, roles, nuevaEmpresaId);
    }

    @Transactional(readOnly = true)
    public Optional<String> obtenerConfig(Long empresaId, String clave) {
        return empresaConfigRepository.findByEmpresaIdAndClave(empresaId, clave)
                .map(EmpresaConfigJpa::getValor);
    }

    @Transactional
    public void guardarConfig(Long empresaId, String clave, String valor, String tipo, String descripcion) {
        EmpresaConfigJpa config = empresaConfigRepository.findByEmpresaIdAndClave(empresaId, clave)
                .orElse(new EmpresaConfigJpa(empresaId, clave, valor, tipo, descripcion));
        config.setValor(valor);
        config.setTipo(tipo);
        config.setDescripcion(descripcion);
        empresaConfigRepository.save(config);
    }
}