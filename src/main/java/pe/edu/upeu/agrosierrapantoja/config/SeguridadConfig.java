package pe.edu.upeu.agrosierrapantoja.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import pe.edu.upeu.agrosierrapantoja.seguridad.ErrorSeguridad;
import pe.edu.upeu.agrosierrapantoja.seguridad.JwtFiltro;
import java.time.Clock;

@Configuration
@EnableMethodSecurity
public class SeguridadConfig {
    @Bean
    Clock reloj() { return Clock.systemUTC(); }
    @Bean
    PasswordEncoder contrasenas() { return new BCryptPasswordEncoder(); }

    @Bean
    FilterRegistrationBean<JwtFiltro> registroFiltro(JwtFiltro filtro) {
        var registro = new FilterRegistrationBean<>(filtro);
        registro.setEnabled(false);
        return registro;
    }

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, JwtFiltro filtro, ErrorSeguridad errores) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, causa) -> errores.escribir(req, res,
                                HttpStatus.UNAUTHORIZED, "Debes iniciar sesión"))
                        .accessDeniedHandler((req, res, causa) -> errores.escribir(req, res,
                                HttpStatus.FORBIDDEN, "No tienes el privilegio requerido")))
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/usuarios/me").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/lotes/*/labores").hasAuthority("LABOR_LEER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/lotes", "/api/v1/lotes/*").hasAuthority("LOTE_LEER")
                        .requestMatchers(HttpMethod.POST, "/api/v1/labores").hasAuthority("LABOR_CREAR")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/labores/*").hasAuthority("LABOR_EDITAR")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/labores/*").hasAuthority("LABOR_ELIMINAR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/lotes/*/cerrar-campania").hasAuthority("CAMPANIA_CERRAR")
                        .anyRequest().denyAll())
                .addFilterBefore(filtro, UsernamePasswordAuthenticationFilter.class).build();
    }
}
