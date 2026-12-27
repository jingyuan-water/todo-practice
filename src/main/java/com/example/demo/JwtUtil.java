package com.example.demo;

import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Claims;
import java.util.Date;

@Component
public class JwtUtil {
    @Value("${jwt.secret}")
    private String secret;
    private static final long ACCESS_MS = 15 * 60 * 1000L;  //提前定好access和refresh的有效时长
    private static final long REFRESH_MS = 7 * 24 * 60 * 60 * 1000L;
    private SecretKey key(){        //采用utf-8形式
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generate(String username,String type,long version,long expireMs){     //造token的机器
        return Jwts.builder()
                .subject(username)
                .claim("type",type)
                .claim("version",version)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expireMs))
                .signWith(key())
                .compact();
    }

    public String generateAccess(String username,long version){     //制造access的token
        return generate(username,"access",version,ACCESS_MS);
    }

    public String generateRefresh(String username,long version){        //续refresh的token
        return generate(username,"refresh",version,REFRESH_MS);
    }

    public Claims parse(String token){      //验票的机器
        return Jwts.parser().verifyWith(key()).build()
                .parseSignedClaims(token).getPayload();     //顺便验证是否被篡改了
    }

    public String username(String token){ return parse(token).getSubject();}    //获取sub里的username
    public String type(String token){ return parse(token).get("type",String.class);}    //获取自定义的type
    public Long version(String token){ return parse(token).get("version",Number.class).longValue();} //获取自定义的version(由于反序列化后是Integer类，直接写Long.class会报错)
    public long accessExpiresInSeconds() { return ACCESS_MS / 1000; }
    public long refreshExpiresInSeconds() { return REFRESH_MS / 1000; }
    void setSecretForTest(String s) { this.secret = s; }

}
