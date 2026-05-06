package com.example.Authapp.controller;


import com.example.Authapp.dto.LoginRequest;
import com.example.Authapp.dto.RefreshTokenRefreshBody;
import com.example.Authapp.dto.TokenResponse;
import com.example.Authapp.dto.Userdto;
import com.example.Authapp.entity.RefreshToken;
import com.example.Authapp.entity.User;
import com.example.Authapp.repository.RefreshTokenRepository;
import com.example.Authapp.repository.UserRepository;
import com.example.Authapp.security.CookiesService;
import com.example.Authapp.security.JwtService;
import com.example.Authapp.service.impl.AuthServiceimpl;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/Auth")
@AllArgsConstructor
public class AuthController {

    private final AuthServiceimpl authServiceimpl;

    private final AuthenticationManager authenticationManager;

    private final UserRepository userRepository;

    private final RefreshTokenRepository refreshTokenRepository;

    private final CookiesService cookiesService;

    private final JwtService jwtService;

    private final ModelMapper modelMapper;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest loginRequest, HttpServletResponse servletResponse){
       Authentication authentication =  authenticate(loginRequest);
        User user = userRepository.findByEmail(loginRequest.email()).orElseThrow(() -> new BadCredentialsException("Invalid Username or password"));
        if(!user.isEnable()){
            throw  new DisabledException("user is disable");
        }

        String jti = UUID.randomUUID().toString();

        var refreshTokenob = RefreshToken.builder()
                .jti(jti)
                .user(user)
                .createdAt(Instant.now())
                .expiredAt(Instant.now().plusSeconds(jwtService.getRefreshTtlSeconds()))
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshTokenob);

        // Attach accessToken
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user,refreshTokenob.getJti());

        // Attach refresh token
        cookiesService.attachRefreshCookie(servletResponse,refreshToken,(int)jwtService.getRefreshTtlSeconds());
        cookiesService.addNoStoreHeaders(servletResponse);

       TokenResponse tokenResponse =  TokenResponse.of(accessToken, refreshToken,jwtService.getAccessTtlSeconds(), modelMapper.map(user, Userdto.class));
        return ResponseEntity.ok(tokenResponse);

    }

    // Refresh Token Read and Update:
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refreshToken(@RequestBody(required = false)
                                                          RefreshTokenRefreshBody body,
                                                      HttpServletResponse response,
                                                      HttpServletRequest request){
                      String refreshToken = readRefreshTokenFromRequest(body,request).orElseThrow(() -> new BadCredentialsException("RefreshToken is Misssing"));

                      if(!jwtService.isRefreshToken(refreshToken)){
                          throw new BadCredentialsException("Invalid Refresh Token");
                      }

                      String jti = jwtService.getJti(refreshToken);
                      UUID userid = jwtService.getUserId(refreshToken);
                      RefreshToken storedrefreshToken = refreshTokenRepository.findByJti(jti).orElseThrow(() -> new BadCredentialsException("Invaild refresh Token"));

                      if(storedrefreshToken.isRevoked()){
                          throw new BadCredentialsException("Token is expired or Revoked ");
                      }
                      if(storedrefreshToken.getExpiredAt().isBefore(Instant.now())){
                          throw new BadCredentialsException("Token is Expired");
                      }

                      if(!storedrefreshToken.getUser().getId().equals(userid)){
                          throw  new BadCredentialsException("Token is mismatch");
                      }

                      //  Rotate Refresh Token:
                      storedrefreshToken.setRevoked(true);
                      String newjti = UUID.randomUUID().toString();
                      storedrefreshToken.setReplacedByToken(newjti);
                      refreshTokenRepository.save(storedrefreshToken);

                 User user = userRepository.findById(storedrefreshToken.getUser().getId())
                       .orElseThrow(() -> new BadCredentialsException("User not found"));

                      var newRefreshTokenOb = RefreshToken.builder()
                              .jti(newjti)
                              .user(user)
                              .revoked(false)
                              .createdAt(Instant.now())
                              .expiredAt(Instant.now().plusSeconds(jwtService.getRefreshTtlSeconds()))
                              .build();
                      refreshTokenRepository.save(newRefreshTokenOb);
                      String newAccessToken = jwtService.generateAccessToken(user);
                      String newRefreshToken = jwtService.generateRefreshToken(user,newRefreshTokenOb.getJti());

                      cookiesService.attachRefreshCookie(response,newRefreshToken,(int) jwtService.getRefreshTtlSeconds());
                      cookiesService.addNoStoreHeaders(response);

                      return ResponseEntity.ok(TokenResponse.of(newAccessToken,newRefreshToken,jwtService.getAccessTtlSeconds(),modelMapper.map(user,Userdto.class)));


//                      User user = userRepository.findById(userid).orElseThrow(() -> new BadCredentialsException("User Is not found with this Id"));

    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request,  HttpServletResponse response){
         readRefreshTokenFromRequest(null,request).ifPresent(token -> {
             try {
                 if(jwtService.isRefreshToken(token)){
                     String jti = jwtService.getJti(token);
                     refreshTokenRepository.findByJti(jti).ifPresent(rt ->{
                         rt.setRevoked(true);
                         refreshTokenRepository.save(rt);
                     });
                 }
             }catch (JwtException ignored){

             }
         });
         cookiesService.clearTheRefreshCookie(response);
         cookiesService.addNoStoreHeaders(response);
        SecurityContextHolder.clearContext();
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }


    // Read the Token From the Cookies or From the Request:
    private Optional<String> readRefreshTokenFromRequest(RefreshTokenRefreshBody body, HttpServletRequest request) {
                if(request.getCookies() != null){
                    Optional<String> fromcookie = Arrays.stream(request.getCookies())
                            .filter( c -> cookiesService.getRefreshTokenCookieName().equals(c.getName()))
                            .map(Cookie ::getValue)
                            .filter( v -> !v.isBlank())
                            .findFirst();

                    if(fromcookie.isPresent()){
                        return fromcookie;
                    }
                }
                if(body != null && body.refreshToken() != null && !body.refreshToken().isBlank()){
                    return Optional.of(body.refreshToken());

                }

                String refreshHeader = request.getHeader("X-Refresh-Token");
                if(refreshHeader != null && !refreshHeader.isBlank()){
                    return Optional.of(refreshHeader.trim());
                }

                 // Auth Header
               String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
                if(authHeader != null && authHeader.regionMatches(true,0,"Bearer",0,7)){

                   String candiate = authHeader.substring(7).trim();
                   if(!candiate.isEmpty()){
                       try{
                           if(jwtService.isRefreshToken(candiate)){
                               return Optional.of(candiate);
                           }
                       }catch (Exception ignored){

                       }
                   }
                }
               return Optional.empty();

    }

    private Authentication authenticate(LoginRequest loginRequest) {
        try{
            return authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginRequest.email(),loginRequest.password()));
        }catch (Exception e){
            throw new BadCredentialsException("Invalid Username or password");
        }
    }

    @PostMapping("/register")
    public ResponseEntity<Userdto> registerUser(@RequestBody Userdto userdto){
        return ResponseEntity.status(HttpStatus.OK).body(authServiceimpl.registerUser(userdto));
    }
}
