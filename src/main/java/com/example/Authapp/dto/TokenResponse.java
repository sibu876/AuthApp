package com.example.Authapp.dto;

public record TokenResponse(
        String accessToken,
        String refreshtoken,
        long expireseIn,
        String tokenType,
        Userdto userdto
) {
    public static TokenResponse of(String accessToken, String refreshtoken, long expireseIn, Userdto user){
        return  new TokenResponse(accessToken,refreshtoken,expireseIn,"Bearer",user);
    }
}
