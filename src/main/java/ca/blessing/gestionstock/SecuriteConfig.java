package ca.blessing.gestionstock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableMethodSecurity
public class SecuriteConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService utilisateurs(
            PasswordEncoder encodeur,
            @Value("${securite.montreal.password}") String motDePasseMontreal,
            @Value("${securite.laval.password}") String motDePasseLaval) {

        UserDetails montreal = User.withUsername("montreal")
                .password(encodeur.encode(motDePasseMontreal))
                .authorities("STOCK_MONTREAL")
                .build();

        UserDetails laval = User.withUsername("laval")
                .password(encodeur.encode(motDePasseLaval))
                .authorities("STOCK_LAVAL")
                .build();

        return new InMemoryUserDetailsManager(montreal, laval);
    }

    @Bean
    public SecurityFilterChain securite(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(regles -> regles
                .anyRequest().authenticated()
        );
        http.httpBasic(withDefaults());

        return http.build();
    }
}