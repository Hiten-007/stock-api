package org.stockmarket.stockapi.service.impl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.stockmarket.stockapi.dto.response.PriceAlertResponse;
import org.stockmarket.stockapi.entity.User;
import org.stockmarket.stockapi.enums.AlertDirection;
import org.stockmarket.stockapi.service.EmailService;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private static final String APP_NAME = "StockAPI";

    /** Configurable via app.mail.from; defaults to noreply@stockapi.local for local dev. */
    @Value("${app.mail.from:noreply@stockapi.local}")
    private String fromAddress;

    private final JavaMailSender mailSender;

    // ── Public API ────────────────────────────────────────────────────

    @Override
    @Async("taskExecutor")
    public void sendPriceAlertEmail(User user, PriceAlertResponse alert, BigDecimal currentPrice) {
        log.info("[EMAIL] Preparing PRICE_ALERT email for userId={} symbol={} alertId={}",
                user.getId(), alert.getSymbol(), alert.getAlertId());
        String subject = buildAlertSubject(alert);
        String html    = buildPriceAlertHtml(user, alert, currentPrice);
        doSend(user.getEmail(), subject, html);
    }

    // ── HTML builders ─────────────────────────────────────────────────

    private String buildPriceAlertHtml(User user, PriceAlertResponse alert, BigDecimal currentPrice) {
        boolean isAbove = alert.getDirection() == AlertDirection.ABOVE;

        String arrowEmoji   = isAbove ? "&#128200;" : "&#128201;";   // 📈 / 📉
        String dirLabel     = isAbove ? "risen above" : "fallen below";
        String badgeColor   = isAbove ? "#22c55e" : "#ef4444";
        String priceStr     = "$" + currentPrice.setScale(2, RoundingMode.HALF_UP).toPlainString();
        String thresholdStr = "$" + alert.getThreshold().setScale(2, RoundingMode.HALF_UP).toPlainString();

        String body = """
                <h2 style="margin:0 0 16px;font-size:24px;color:#1e293b;font-weight:700;">
                  %s Price Alert Triggered %s
                </h2>
                <p style="margin:0 0 12px;font-size:15px;line-height:1.7;color:#475569;">
                  Hi %s, the price of <strong style="color:#1e293b;">%s (%s)</strong> has
                  <strong>%s</strong> your target threshold.
                </p>

                <table role="presentation" cellpadding="0" cellspacing="0" width="100%%"
                       style="margin:24px 0;background:#f8fafc;border-radius:12px;
                              border:1px solid #e2e8f0;overflow:hidden;">
                  <tr>
                    <td style="padding:20px 24px;">
                      <table role="presentation" cellpadding="0" cellspacing="0" width="100%%">
                        <tr>
                          <td style="padding:8px 0;font-size:14px;color:#64748b;width:50%%;">
                            Current Price
                          </td>
                          <td style="padding:8px 0;font-size:18px;font-weight:700;
                                     color:%s;text-align:right;">
                            %s
                          </td>
                        </tr>
                        <tr>
                          <td style="padding:8px 0;font-size:14px;color:#64748b;
                                     border-top:1px solid #e2e8f0;">
                            Your Threshold
                          </td>
                          <td style="padding:8px 0;font-size:16px;font-weight:600;
                                     color:#475569;text-align:right;border-top:1px solid #e2e8f0;">
                            %s
                          </td>
                        </tr>
                        <tr>
                          <td style="padding:8px 0;font-size:14px;color:#64748b;
                                     border-top:1px solid #e2e8f0;">
                            Direction
                          </td>
                          <td style="padding:8px 0;text-align:right;border-top:1px solid #e2e8f0;">
                            <span style="display:inline-block;padding:3px 10px;
                                         background-color:%s;border-radius:20px;
                                         font-size:12px;font-weight:700;color:#ffffff;
                                         letter-spacing:0.5px;">
                              %s
                            </span>
                          </td>
                        </tr>
                      </table>
                    </td>
                  </tr>
                </table>

                <p style="margin:0 0 0;font-size:13px;line-height:1.6;color:#94a3b8;">
                  This alert has been automatically removed once triggered.
                  You can create a new alert at any time from the app.
                </p>
                """.formatted(
                escapeHtml(alert.getSymbol()),
                arrowEmoji,
                escapeHtml(user.getUsername()),
                escapeHtml(alert.getSymbolName()),
                escapeHtml(alert.getSymbol()),
                dirLabel,
                badgeColor,
                priceStr,
                thresholdStr,
                badgeColor,
                alert.getDirection().name()
        );

        return htmlHeader() + body + htmlFooter();
    }

    private String buildAlertSubject(PriceAlertResponse alert) {
        boolean isAbove = alert.getDirection() == AlertDirection.ABOVE;
        return String.format("[%s] %s is now %s $%s",
                APP_NAME,
                alert.getSymbol(),
                isAbove ? "above" : "below",
                alert.getThreshold().setScale(2, RoundingMode.HALF_UP).toPlainString());
    }

    // ── Shared HTML fragments ─────────────────────────────────────────

    private String htmlHeader() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>StockAPI Alert</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f1f5f9;
                             font-family:'Segoe UI',Arial,sans-serif;">
                  <table role="presentation" cellpadding="0" cellspacing="0" width="100%%"
                         style="background-color:#f1f5f9;padding:32px 0;">
                    <tr><td align="center">
                      <table role="presentation" cellpadding="0" cellspacing="0" width="600"
                             style="background-color:#ffffff;border-radius:12px;
                                    box-shadow:0 4px 24px rgba(0,0,0,0.08);overflow:hidden;">

                        <tr>
                          <td style="background-color:#1e293b;padding:28px 40px;text-align:center;">
                            <span style="color:#ffffff;font-size:22px;font-weight:700;
                                         letter-spacing:0.5px;">&#128200; StockAPI</span>
                          </td>
                        </tr>

                        <tr><td style="padding:40px 40px 32px;">
                """;
    }

    private String htmlFooter() {
        return """
                        </td></tr>

                        <tr>
                          <td style="background-color:#f8fafc;padding:20px 40px;text-align:center;
                                     border-top:1px solid #e2e8f0;">
                            <p style="margin:0;font-size:12px;color:#94a3b8;">
                              You are receiving this email because you set up a price alert on StockAPI.<br>
                              &copy; 2026 StockAPI. All rights reserved.
                            </p>
                          </td>
                        </tr>

                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """;
    }

    // ── Low-level send ────────────────────────────────────────────────

    private void doSend(String to, String subject, String htmlBody) {
        log.info("[EMAIL] Sending PRICE_ALERT to={} subject=\"{}\" thread={}",
                to, subject, Thread.currentThread().getName());
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("[EMAIL] PRICE_ALERT sent successfully to={}", to);
        } catch (MessagingException e) {
            log.error("[EMAIL] SMTP failure: to={} error={}", to, e.getMessage(), e);
        } catch (Exception e) {
            log.error("[EMAIL] Unexpected failure: to={} error={}", to, e.getMessage(), e);
        }
    }

    // ── Utility ───────────────────────────────────────────────────────

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input
                .replace("&",  "&amp;")
                .replace("<",  "&lt;")
                .replace(">",  "&gt;")
                .replace("\"", "&quot;")
                .replace("'",  "&#x27;");
    }
}
