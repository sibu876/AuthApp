package com.example.Authapp.config;


import com.example.Authapp.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordgenr(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)throws  Exception{

           http.csrf(csrf -> csrf.disable())
                   .cors(Customizer.withDefaults())
                   .sessionManagement(sm-> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                   .authorizeHttpRequests(authorizeHttprequest ->
                   authorizeHttprequest.requestMatchers("/user/adduser").permitAll()
                           .requestMatchers("/Auth/register").permitAll()
                           .requestMatchers("/Auth/login").permitAll()
                           .anyRequest().authenticated())
                   .exceptionHandling(ex->ex.authenticationEntryPoint((request, response, auth) -> {
                                auth.printStackTrace();
                               response.setContentType("application/json");
                       String message = "unauthorized access " + auth.getMessage();
                       Map<String, String> errormap = Map.of("message", message, "status", String.valueOf(401));
                       String json = new ObjectMapper().writeValueAsString(errormap);
                       response.getWriter().write(json);


                   }   ))
                   .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
           return http.build();
    }


    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration){
        return configuration.getAuthenticationManager();
    }
    
//    @Bean
//    public UserDetailsService users(){
//        User.UserBuilder userBuilder = User.withDefaultPasswordEncoder();
//
//        UserDetails user1 =  userBuilder.username("Rahul").password("Rahul@123").roles("ADMIN").build();
//        UserDetails user2 = userBuilder.username("Rohit").password("Rohit@124").roles("ADMIN").build();
//        UserDetails user3 = userBuilder.username("Rohan").password("Rohan@124").roles("ADMIN").build();
//
//        return new InMemoryUserDetailsManager(user1,user2,user3);
//    }

}
