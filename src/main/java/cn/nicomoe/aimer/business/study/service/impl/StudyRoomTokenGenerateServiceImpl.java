package cn.nicomoe.aimer.business.study.service.impl;

import cn.hutool.core.codec.Base64;
import cn.hutool.core.util.HexUtil;
import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.json.JSONObject;
import cn.nicomoe.aimer.business.study.service.StudyRoomTokenGenerateService;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * 自习室小程序 Token（JWT）服务实现。
 */
@Service
public class StudyRoomTokenGenerateServiceImpl implements StudyRoomTokenGenerateService {

    /**
     * 上游 JWT 签名密钥（十六进制字符串，签名前需解码为字节）
     */
    private static final String SECRET_HEX = "ab07abb72ba2";

    /**
     * Token 有效期：360 天（秒），与上游签发规则一致
     */
    private static final long VALID_SECONDS = 360L * 24 * 60 * 60;

    /**
     * JWT Header，字段顺序与上游一致
     */
    private static final String HEADER_JSON = "{\"typ\":\"JWT\",\"alg\":\"HS256\"}";

    @Override
    public String generate(Long userId) {
        long notBefore = Instant.now().getEpochSecond();
        return this.generate(userId, notBefore, notBefore + VALID_SECONDS);
    }

    /**
     * 生成自习室 Token：指定生效时间与过期时间（epoch 秒）。
     */
    private String generate(Long userId, long notBefore, long expire) {
        String payloadJson = new JSONObject(true)
                .set("userid", userId)
                .set("exp", expire)
                .set("nbf", notBefore)
                .toString();
        String signingInput = Base64.encodeUrlSafe(HEADER_JSON) + "." + Base64.encodeUrlSafe(payloadJson);
        HMac hmac = new HMac(HmacAlgorithm.HmacSHA256, HexUtil.decodeHex(SECRET_HEX));
        byte[] signature = hmac.digest(signingInput.getBytes(StandardCharsets.US_ASCII));
        return signingInput + "." + Base64.encodeUrlSafe(signature);
    }
}
