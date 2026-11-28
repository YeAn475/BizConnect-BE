package com.springboot.bizconnect.domain.auth.email;

import com.springboot.bizconnect.domain.auth.email.dto.EmailVerificationResponseDto;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * 회원가입 이메일 인증.
 * 1) /api/auth/email/send   : 6자리 코드를 만들어 Redis에 5분 저장하고 메일로 보냄 (1분에 1번)
 * 2) /api/auth/email/verify : 코드가 맞으면 "인증 완료" 표시를 30분 저장 (5번 틀리면 코드 폐기)
 * 3) 회원가입 시 consumeVerified() 로 인증 완료 표시를 확인하고 지움
 */
@Slf4j
@Service
public class EmailVerificationService {

    private static final String CODE_KEY = "EV:code:";
    private static final String TRY_KEY = "EV:try:";
    private static final String COOLDOWN_KEY = "EV:cooldown:";
    private static final String VERIFIED_KEY = "EV:verified:";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final UserRepository userRepository;
    private final EmailVerificationProperties props;
    private final String mailUsername;

    public EmailVerificationService(@Qualifier("redisTemplate") RedisTemplate<String, String> redisTemplate,
                                    ObjectProvider<JavaMailSender> mailSenderProvider,
                                    UserRepository userRepository,
                                    EmailVerificationProperties props,
                                    @Value("${spring.mail.username:}") String mailUsername) {
        this.redisTemplate = redisTemplate;
        this.mailSenderProvider = mailSenderProvider;
        this.userRepository = userRepository;
        this.props = props;
        this.mailUsername = mailUsername;
    }

    public static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public EmailVerificationResponseDto sendCode(String rawEmail) {
        String email = normalize(rawEmail);
        if (userRepository.existsByEmail(email)) throw new RuntimeException("이미 가입된 이메일입니다.");

        Long cooldown = redisTemplate.getExpire(COOLDOWN_KEY + email, TimeUnit.SECONDS);
        if (cooldown != null && cooldown > 0) {
            throw new RuntimeException("인증코드는 " + cooldown + "초 후에 다시 요청할 수 있습니다.");
        }

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        deliver(email, code);

        redisTemplate.opsForValue().set(CODE_KEY + email, code, props.getCodeTtlSeconds(), TimeUnit.SECONDS);
        redisTemplate.delete(TRY_KEY + email);
        redisTemplate.delete(VERIFIED_KEY + email);
        redisTemplate.opsForValue().set(COOLDOWN_KEY + email, "1", props.getResendCooldownSeconds(), TimeUnit.SECONDS);

        return EmailVerificationResponseDto.builder()
                .message("인증코드를 보냈습니다. 메일함(스팸함 포함)을 확인해주세요.")
                .expiresInSeconds(props.getCodeTtlSeconds())
                .resendAfterSeconds(props.getResendCooldownSeconds())
                .build();
    }

    public EmailVerificationResponseDto verifyCode(String rawEmail, String code) {
        String email = normalize(rawEmail);
        String saved = redisTemplate.opsForValue().get(CODE_KEY + email);
        if (saved == null) throw new RuntimeException("인증코드가 만료되었습니다. 인증코드를 다시 요청해주세요.");

        Long tries = redisTemplate.opsForValue().increment(TRY_KEY + email);
        redisTemplate.expire(TRY_KEY + email, props.getCodeTtlSeconds(), TimeUnit.SECONDS);
        if (tries != null && tries > props.getMaxAttempts()) {
            redisTemplate.delete(CODE_KEY + email);
            throw new RuntimeException("입력 횟수를 초과했습니다. 인증코드를 다시 요청해주세요.");
        }
        if (!saved.equals(code == null ? "" : code.trim())) {
            throw new RuntimeException("인증코드가 일치하지 않습니다. (" + tries + "/" + props.getMaxAttempts() + ")");
        }

        redisTemplate.delete(CODE_KEY + email);
        redisTemplate.delete(TRY_KEY + email);
        redisTemplate.opsForValue().set(VERIFIED_KEY + email, "1", props.getVerifiedTtlSeconds(), TimeUnit.SECONDS);

        return EmailVerificationResponseDto.builder()
                .message("이메일 인증이 완료되었습니다.")
                .expiresInSeconds(props.getVerifiedTtlSeconds())
                .resendAfterSeconds(0)
                .build();
    }

    /** 회원가입 직전에 호출: 인증을 마친 이메일인지 확인하고 표시를 지운다. */
    public void consumeVerified(String rawEmail) {
        if (!props.isEnabled()) return;
        String email = normalize(rawEmail);
        Boolean deleted = redisTemplate.delete(VERIFIED_KEY + email);
        if (deleted == null || !deleted) {
            throw new RuntimeException("이메일 인증을 완료해주세요. (인증 후 30분 안에 가입해야 합니다)");
        }
    }

    private void deliver(String email, String code) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || mailUsername == null || mailUsername.isBlank()) {
            if (props.isLogCodeWhenMailUnconfigured()) {
                log.warn("[개발용] 메일 서버 미설정 - {} 인증코드: {}", email, code);
                return;
            }
            throw new RuntimeException("메일 서버가 설정되지 않아 인증코드를 보낼 수 없습니다. 관리자에게 문의해주세요.");
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(new InternetAddress(mailUsername, props.getSenderName(), "UTF-8"));
            helper.setTo(email);
            helper.setSubject("[BizConnect] 회원가입 인증코드: " + code);
            helper.setText(html(code), true);
            sender.send(message);
        } catch (MessagingException | MailException | UnsupportedEncodingException e) {
            log.error("인증 메일 발송 실패: {}", e.getMessage(), e);
            throw new RuntimeException("인증 메일을 보내지 못했습니다. 이메일 주소를 확인하거나 잠시 후 다시 시도해주세요.");
        }
    }

    private String html(String code) {
        long minutes = props.getCodeTtlSeconds() / 60;
        return """
                <div style="font-family:'Apple SD Gothic Neo','Malgun Gothic',sans-serif;max-width:480px;margin:0 auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px">
                  <h2 style="margin:0 0 8px;color:#184f95">BizConnect 이메일 인증</h2>
                  <p style="margin:0 0 20px;color:#475569">회원가입 화면에 아래 인증코드를 입력해주세요.</p>
                  <div style="font-size:32px;font-weight:700;letter-spacing:8px;text-align:center;padding:16px;background:#eef5fd;border-radius:8px;color:#0f172a">%s</div>
                  <p style="margin:20px 0 0;color:#94a3b8;font-size:13px">인증코드는 %d분 동안 유효합니다. 본인이 요청하지 않았다면 이 메일을 무시하세요.</p>
                </div>
                """.formatted(code, minutes);
    }
}
