package com.example.Authapp.controller;


import com.example.Authapp.dto.LoginRequest;
import com.example.Authapp.dto.TokenResponse;
import com.example.Authapp.dto.Userdto;
import com.example.Authapp.entity.RefreshToken;
import com.example.Authapp.entity.User;
import com.example.Authapp.repository.RefreshTokenRepository;
import com.example.Authapp.repository.UserRepository;
import com.example.Authapp.security.JwtService;
import com.example.Authapp.service.impl.AuthServiceimpl;
import lombok.AllArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/Auth")
@AllArgsConstructor
public class AuthController {

    private final AuthServiceimpl authServiceimpl;

    private final AuthenticationManager authenticationManager;

    private final UserRepository userRepository;

    private RefreshTokenRepository refreshTokenRepository;

    private final JwtService jwtService;

    private final ModelMapper modelMapper;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody LoginRequest loginRequest){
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
                .expiredAt(Instant.now().plusSeconds(jwtService.getAccessTtlSeconds()))
                .revoked(false)
                .build();

        refreshTokenRepository.save(refreshTokenob);

        String accessToken = jwtService.generateAccessToken(user);

        String refreshToken = jwtService.generateRefreshToken(user,refreshTokenob.getJti());
       TokenResponse tokenResponse =  TokenResponse.of(accessToken, refreshToken,jwtService.getAccessTtlSeconds(), modelMapper.map(user, Userdto.class));
        return ResponseEntity.ok(tokenResponse);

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
