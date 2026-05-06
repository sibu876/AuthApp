package com.example.Authapp.security;

import com.example.Authapp.entity.Provider;
import com.example.Authapp.entity.RefreshToken;
import com.example.Authapp.entity.User;
import com.example.Authapp.repository.RefreshTokenRepository;
import com.example.Authapp.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private final UserRepository userRepository;

    private final JwtService jwtService;
    private final  CookiesService cookiesService;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${app.auth.frontend.success-redirect}")
    private String frontendSuceessurl;

    @Override
    @Transactional
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        logger.info("Successful Authentication");
        logger.info(authentication.toString());

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        String registrationId = "unknown";
        if(authentication instanceof OAuth2AuthenticationToken token){
            registrationId = token.getAuthorizedClientRegistrationId();
        }
        logger.info("registrationId: " + registrationId);
        logger.info("user:" + oAuth2User.getAttributes().toString());


        User user;
        switch (registrationId){
            case  "google"-> {
                String googleId = oAuth2User.getAttributes().getOrDefault("sub", "").toString();

                String email = oAuth2User.getAttributes().getOrDefault("email", "").toString();
                String name = oAuth2User.getAttributes().getOrDefault("name", "").toString();
                String picture = oAuth2User.getAttributes().getOrDefault("picture", "").toString();

                User newuser = User.builder()
                        .email(email)
                        .name(name)
                        .image(picture)
                        .provider(Provider.GOOGLE)
                        .providerId(googleId)
                        .build();

                user = userRepository.findByEmail(email).orElseGet(() -> userRepository.save(newuser));


            }

            case "github" ->{
                String githubId = oAuth2User.getAttributes().getOrDefault("id", "").toString();

                String name = oAuth2User.getAttributes().getOrDefault("login", "").toString();
                String picture = oAuth2User.getAttributes().getOrDefault("avatar_url", "").toString();
                String email = (String) oAuth2User.getAttributes().get("email");
                if(email == null){
                    email = name + "@gmail.com";
                }

                User newuser = User.builder()
                        .email(email)
                        .name(name)
                        .image(picture)
                        .provider(Provider.GITHUB)
                        .providerId(githubId)
                        .build();

                user = userRepository.findByEmail(email).orElseGet(() -> userRepository.save(newuser));

            }


            default ->{
                throw  new RuntimeException("Invalid the Session Id");
            }
        }


        String jti = UUID.randomUUID().toString();
       RefreshToken refreshToken1 =  RefreshToken.builder().jti(jti)
               .user(user)
               .revoked(false).createdAt(Instant.now())
               .expiredAt(Instant.now().plusSeconds(jwtService.getRefreshTtlSeconds())).build();
        refreshTokenRepository.save(refreshToken1);

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user,jti);

        cookiesService.attachRefreshCookie(response,refreshToken,(int)jwtService.getRefreshTtlSeconds());

//        response.getWriter().write("Login Successful");
        response.sendRedirect(frontendSuceessurl);
    }

}
