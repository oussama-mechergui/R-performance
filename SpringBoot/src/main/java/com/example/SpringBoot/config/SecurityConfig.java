package com.example.SpringBoot.config;

import com.example.SpringBoot.security.JwtAuthenticationEntryPoint;
import com.example.SpringBoot.security.JwtAuthenticationFilter;
import com.example.SpringBoot.security.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationEntryPoint unauthorizedHandler;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private JwtUtils jwtUtils;

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config)
            throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
                // IMPORTANT: Activer CORS avec la configuration de WebConfig
                .cors(cors -> {})
                .csrf(csrf -> csrf.disable())
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(unauthorizedHandler))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth ->
                        auth
                                // ========== PUBLIC ENDPOINTS ==========
                                .requestMatchers("/auth/**").permitAll()
                                .requestMatchers("/public/**").permitAll()
                                .requestMatchers("/users/register").permitAll()
                                .requestMatchers("/users/send-verification").permitAll()
                                .requestMatchers("/users/verify").permitAll()
                                .requestMatchers("/users/forgot-password").permitAll()
                                .requestMatchers("/users/reset-password").permitAll()
                                .requestMatchers("/users/debug/**").permitAll()
                                .requestMatchers("/documents/upload/**").permitAll()
                                .requestMatchers("/profile-image/upload/**").permitAll()
                                .requestMatchers("/auth/refresh-token").permitAll()



                                // Anciens endpoints (compatibilité)
                                .requestMatchers("/user/send-code").permitAll()
                                .requestMatchers("/user/verify-code").permitAll()
                                .requestMatchers("/user/reset-password").permitAll()
                                .requestMatchers("/user/debug-user/**").permitAll()
                                .requestMatchers("/user/forgot-password/**").permitAll()
                                .requestMatchers("/athletes/addAthlete").permitAll()
                                .requestMatchers("/coachs/addCoach").permitAll()
                                .requestMatchers("/staff-medical/addStaff").permitAll()
                                .requestMatchers("/admins/addAdmin").permitAll()

                                // STATIC RESOURCES
                                .requestMatchers("/static/**").permitAll()
                                .requestMatchers("/images/**").permitAll()
                                .requestMatchers("/*.png", "/*.jpg", "/*.jpeg", "/*.gif", "/*.svg").permitAll()
                                .requestMatchers("/static/images/**").permitAll()
                                .requestMatchers("/profile-image/upload/**").permitAll()

                                // ========== AUTHENTICATED ENDPOINTS ==========
                                .requestMatchers("/users/**").authenticated()
                                .requestMatchers("/admin/**").authenticated()
                                .requestMatchers("/documents/info/**").authenticated()
                                .requestMatchers("/documents/view/**").hasRole("ADMIN")
                                .requestMatchers("/documents/download/**").hasRole("ADMIN")
                                .requestMatchers("/documents/delete/**").hasRole("ADMIN")
                                .requestMatchers("/documents/verify/**").hasRole("ADMIN")
                                .requestMatchers("/profile-image/delete/**").authenticated()

                                // COACH ENDPOINTS
                                .requestMatchers("/coaches/*/athletes").authenticated()
                                .requestMatchers("/coaches/*/seances").authenticated()
                                .requestMatchers("/coaches/seances/**").authenticated()
                                .requestMatchers("/coaches/*/seances/**").authenticated()
                                .requestMatchers("/coaches/athletes/*/seances").authenticated()
                                .requestMatchers("/coaches/*/addSeance").authenticated()
                                .requestMatchers("/coaches/athletes/all").authenticated()

                                // ========== NOUVEAUX ENDPOINTS STAFF-COACH ASSIGNMENT ==========
                                // Staff assignment for coaches (accessible par COACH et ADMIN)
                                .requestMatchers("/coaches/*/available-staff").authenticated()
                                .requestMatchers("/coaches/*/assign-staff/**").authenticated()
                                .requestMatchers("/coaches/*/remove-staff").authenticated()
                                .requestMatchers("/coaches/*/assigned-staff").authenticated()

                                // Admin endpoints for staff assignment
                                .requestMatchers("/admin/coaches/*/available-staff").hasRole("ADMIN")

                                // ATHLETE ENDPOINTS
                                .requestMatchers("/athletes/*/my-seances").authenticated()
                                .requestMatchers("/athletes/*/available-coaches").authenticated()
                                .requestMatchers("/athletes/*/assign-coach/*").authenticated()
                                .requestMatchers("/athletes/*/remove-coach").authenticated()
                                .requestMatchers("/athletes/*/assigned-coach").authenticated()

                                // AI ENDPOINTS
                                .requestMatchers("/ai/analyze").authenticated()
                                .requestMatchers("/ai/validate-licences").authenticated()
                                .requestMatchers("/ai/analyze/**").authenticated()

                                // CONSEIL ENDPOINTS
                                .requestMatchers("/conseils/addConseil").authenticated()
                                .requestMatchers("/conseils/updateConseil/**").authenticated()
                                .requestMatchers("/conseils/deleteConseil/**").authenticated()
                                .requestMatchers("/conseils/getConseilById/**").authenticated()
                                .requestMatchers("/conseils/getAllConseils").authenticated()
                                .requestMatchers("/conseils/athlete/**").authenticated()
                                .requestMatchers("/conseils/staff/**").authenticated()

                                // DASHBOARD ENDPOINTS
                                .requestMatchers("/dashboards/addDashboard").authenticated()
                                .requestMatchers("/dashboards/updateDashboard/**").authenticated()
                                .requestMatchers("/dashboards/deleteDashboard/**").authenticated()
                                .requestMatchers("/dashboards/getDashboardById/**").authenticated()
                                .requestMatchers("/dashboards/getAllDashboards").authenticated()
                                .requestMatchers("/dashboards/athlete/**").authenticated()
                                .requestMatchers("/dashboards/licence/**").authenticated()
                                .requestMatchers("/dashboards/categorie/**").authenticated()
                                .requestMatchers("/dashboards/saison/**").authenticated()
                                .requestMatchers("/dashboards/age-range").authenticated()
                                .requestMatchers("/dashboards/athlete/{athleteId}/enriched").authenticated()



                                // MESURES ENDPOINTS
                                .requestMatchers("/mesures/addMesure").authenticated()
                                .requestMatchers("/mesures/updateMesure/**").authenticated()
                                .requestMatchers("/mesures/deleteMesure/**").authenticated()
                                .requestMatchers("/mesures/getMesureById/**").authenticated()
                                .requestMatchers("/mesures/getAllMesures").authenticated()
                                .requestMatchers("/mesures/dashboard/**").authenticated()
                                .requestMatchers("/mesures/type/**").authenticated()
                                .requestMatchers("/mesures/date-range").authenticated()
                                .requestMatchers("/mesures/poids-greater-than/**").authenticated()
                                .requestMatchers("/mesures/imc-greater-than/**").authenticated()
                                .requestMatchers("/mesures/pourcentage-mg-greater-than/**").authenticated()
                                .requestMatchers("/mesures/donnees-specifiques").authenticated()
                                .requestMatchers("/mesures/dashboard/*/derniere").authenticated()
                                .requestMatchers("/mesures/dashboard/*/recentes").authenticated()
                                .requestMatchers("/mesures/dashboard/*/count").authenticated()
                                .requestMatchers("/mesures/dashboard/*/type/*/derniere").authenticated()

                                // NOUVEAUX ENDPOINTS UNIFIÉS POUR LE PROFIL UTILISATEUR
                                .requestMatchers("/users/me").authenticated()
                                .requestMatchers("/users/me/**").authenticated()

                                // PERFORMANCE ENDPOINTS
                                .requestMatchers("/performances/addPerformance").authenticated()
                                .requestMatchers("/performances/updatePerformance/**").authenticated()
                                .requestMatchers("/performances/deletePerformance/**").authenticated()
                                .requestMatchers("/performances/getPerformanceById/**").authenticated()
                                .requestMatchers("/performances/getAllPerformances").authenticated()
                                .requestMatchers("/performances/dashboard/**").authenticated()
                                .requestMatchers("/performances/date-range").authenticated()
                                .requestMatchers("/performances/min-vitesse/**").authenticated()
                                .requestMatchers("/performances/min-endurance/**").authenticated()
                                .requestMatchers("/performances/min-force/**").authenticated()
                                .requestMatchers("/performances/indicateur-specifique").authenticated()

                                // RAPPORT ENDPOINTS
                                .requestMatchers("/rapports/generer/**").authenticated()
                                .requestMatchers("/rapports/athlete/**").authenticated()
                                .requestMatchers("/rapports/**").authenticated()
                                .requestMatchers("/rapports/delete/**").authenticated()

                                // ========== ADMIN ONLY ENDPOINTS ==========
                                .requestMatchers("/admin/**").hasRole("ADMIN")
                                .requestMatchers("/admin/cleanup-collections").hasRole("ADMIN")
                                .requestMatchers("/admin/cleanup-role-collections").hasRole("ADMIN")
                                .requestMatchers("/admin/cleanup-email-fields").hasRole("ADMIN")
                                .requestMatchers("/admin/fix-user/**").hasRole("ADMIN")

                                // ========== ADMIN ONLY DOCUMENT ENDPOINTS ==========
                                .requestMatchers("/documents/view/**").hasRole("ADMIN")
                                .requestMatchers("/documents/download/**").hasRole("ADMIN")
                                .requestMatchers("/documents/delete/**").hasRole("ADMIN")
                                .requestMatchers("/documents/verify/**").hasRole("ADMIN")
                                .requestMatchers("/documents/info/**").hasRole("ADMIN")
                                .requestMatchers("/admin/force-cleanup-collections").hasRole("ADMIN")
                                .requestMatchers("/users/{id}/update-with-role").hasRole("ADMIN")
                                .requestMatchers("/users/all-with-details").hasRole("ADMIN")

                                // STAFF MEDICAL COACH ASSIGNMENT ENDPOINTS
                                .requestMatchers("/staff/athletes/*/available-coaches").authenticated()
                                .requestMatchers("/staff/athletes/*/assign-coach/**").authenticated()
                                .requestMatchers("/staff/athletes/*/remove-coach").authenticated()
                                .requestMatchers("/staff/athletes/*/assigned-coach").authenticated()

                                // STAFF MEDICAL COACH ASSIGNMENT ENDPOINTS (pour les staffs)
                                .requestMatchers("/staff/athletes/*/available-coaches").authenticated()
                                .requestMatchers("/staff/athletes/*/assign-coach/**").authenticated()
                                .requestMatchers("/staff/athletes/*/remove-coach").authenticated()
                                .requestMatchers("/staff/athletes/*/assigned-coach").authenticated()

                                .requestMatchers("/users/coaches/by-specialty/**").hasRole("STAFF")

                                .requestMatchers("/athletes/{id}/my-seances").authenticated()

                                .requestMatchers("/email/send-seances-plan/**").authenticated()



                                .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter(),
                        UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}