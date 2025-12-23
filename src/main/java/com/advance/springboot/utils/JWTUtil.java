package com.advance.springboot.utils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JWTUtil {
    // Must be at least 256 bits (32+ characters) for HS256 //Server's secret Key
    private static final String SECRET_KEY =
            "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx";

    private static final Key SIGNING_KEY =
            Keys.hmacShaKeyFor(SECRET_KEY.getBytes());

    //Generate JWT token
    public String generateToken(String username,long expiryMin){
        return Jwts.builder().setSubject(username).setIssuedAt(new Date()).
                setExpiration(new Date(System.currentTimeMillis()+expiryMin*60*1000)).
                signWith(SIGNING_KEY,SignatureAlgorithm.HS256).compact();
    }

    //Validating tokens in the request
    public String validateAndExtractToken(String token){
        try{
            return  Jwts.parser().setSigningKey(SIGNING_KEY).build().parseClaimsJws(token).getBody().getSubject();
        }catch(Exception e){
            return null; //Invalid or expired token
        }
    }
}
